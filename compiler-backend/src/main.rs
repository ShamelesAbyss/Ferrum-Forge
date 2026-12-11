use axum::body::{Body, to_bytes};
use axum::extract::State;
use axum::http::{HeaderValue, Request, StatusCode, header};
use axum::response::{IntoResponse, Response};
use axum::routing::{get, post};
use axum::{Json, Router};
use serde::{Deserialize, Serialize};
use std::env;
use std::error::Error;
use std::path::{Path, PathBuf};
use std::process::{Command as StdCommand, Stdio};
use std::sync::Arc;
use std::time::Duration;
use subtle::ConstantTimeEq;
use tempfile::Builder as TempDirBuilder;
use tokio::io::{AsyncRead, AsyncReadExt};
use tokio::net::TcpListener;
use tokio::process::Command;
use tokio::sync::Semaphore;
use tokio::time::timeout;

const WASI_TARGET: &str = "wasm32-wasip1";
const MAX_SOURCE_BYTES: usize = 1024 * 1024;
const MAX_REQUEST_BYTES: usize = 2 * 1024 * 1024;
const MAX_MODULE_BYTES: usize = 16 * 1024 * 1024;
const MAX_DIAGNOSTIC_BYTES: usize = 256 * 1024;
const MIN_TOKEN_BYTES: usize = 32;
const DEFAULT_COMPILE_TIMEOUT_SECS: u64 = 60;
const MAX_COMPILE_TIMEOUT_SECS: u64 = 120;

#[derive(Clone)]
struct AppState {
    bearer_token: Arc<[u8]>,
    rustc_path: Arc<PathBuf>,
    rustc_version: Arc<str>,
    compile_timeout: Duration,
    compile_slot: Arc<Semaphore>,
}

#[derive(Debug, Deserialize)]
#[serde(deny_unknown_fields)]
struct CompileRequest {
    source: String,
    #[serde(default = "default_edition")]
    edition: String,
}

fn default_edition() -> String {
    "2021".to_owned()
}

#[derive(Serialize)]
struct HealthResponse {
    ok: bool,
    target: &'static str,
    rustc_version: String,
    supports_cargo: bool,
    executes_programs: bool,
}

#[derive(Serialize)]
struct ErrorResponse {
    code: &'static str,
    message: &'static str,
    #[serde(skip_serializing_if = "Option::is_none")]
    diagnostics: Option<String>,
    #[serde(skip_serializing_if = "Option::is_none")]
    exit_code: Option<i32>,
    timed_out: bool,
}

#[derive(Debug)]
enum CompileFailure {
    InvalidSource,
    TimedOut,
    CompilerUnavailable,
    CompilerFailed { diagnostics: String, exit_code: i32 },
    ModuleTooLarge,
    Internal,
}

fn json_error(
    status: StatusCode,
    code: &'static str,
    message: &'static str,
    diagnostics: Option<String>,
    exit_code: Option<i32>,
    timed_out: bool,
) -> Response {
    (
        status,
        Json(ErrorResponse {
            code,
            message,
            diagnostics,
            exit_code,
            timed_out,
        }),
    )
        .into_response()
}

fn credentials_match(expected: &[u8], authorization: Option<&HeaderValue>) -> bool {
    let Some(raw) = authorization.and_then(|value| value.to_str().ok()) else {
        return false;
    };
    let Some(provided) = raw.strip_prefix("Bearer ") else {
        return false;
    };
    let provided = provided.as_bytes();
    expected.len() == provided.len() && expected.ct_eq(provided).unwrap_u8() == 1
}

fn validate_edition(edition: &str) -> bool {
    matches!(edition, "2018" | "2021" | "2024")
}

async fn health(State(state): State<AppState>) -> Json<HealthResponse> {
    Json(HealthResponse {
        ok: true,
        target: WASI_TARGET,
        rustc_version: state.rustc_version.to_string(),
        supports_cargo: false,
        executes_programs: false,
    })
}

async fn compile(State(state): State<AppState>, request: Request<Body>) -> Response {
    let headers = request.headers().clone();
    if !credentials_match(&state.bearer_token, headers.get(header::AUTHORIZATION)) {
        return json_error(
            StatusCode::UNAUTHORIZED,
            "unauthorized",
            "A valid bearer token is required.",
            None,
            None,
            false,
        );
    }

    let is_json = headers
        .get(header::CONTENT_TYPE)
        .and_then(|value| value.to_str().ok())
        .is_some_and(|value| value.to_ascii_lowercase().starts_with("application/json"));
    if !is_json {
        return json_error(
            StatusCode::UNSUPPORTED_MEDIA_TYPE,
            "content_type",
            "Send a JSON request body.",
            None,
            None,
            false,
        );
    }

    let body = match to_bytes(request.into_body(), MAX_REQUEST_BYTES).await {
        Ok(body) => body,
        Err(_) => {
            return json_error(
                StatusCode::PAYLOAD_TOO_LARGE,
                "request_too_large",
                "The request exceeds the configured limit.",
                None,
                None,
                false,
            );
        }
    };
    let input: CompileRequest = match serde_json::from_slice(&body) {
        Ok(input) => input,
        Err(_) => {
            return json_error(
                StatusCode::BAD_REQUEST,
                "invalid_request",
                "The request must contain source and an optional supported edition.",
                None,
                None,
                false,
            );
        }
    };
    if input.source.is_empty() || input.source.len() > MAX_SOURCE_BYTES {
        return json_error(
            StatusCode::PAYLOAD_TOO_LARGE,
            "source_size",
            "Source must contain between 1 byte and 1 MiB.",
            None,
            None,
            false,
        );
    }
    if !validate_edition(&input.edition) {
        return json_error(
            StatusCode::BAD_REQUEST,
            "unsupported_edition",
            "Supported Rust editions are 2018, 2021, and 2024.",
            None,
            None,
            false,
        );
    }

    let _slot = match state.compile_slot.clone().try_acquire_owned() {
        Ok(slot) => slot,
        Err(_) => {
            return json_error(
                StatusCode::TOO_MANY_REQUESTS,
                "busy",
                "The compiler is busy; retry after the active compile finishes.",
                None,
                None,
                false,
            );
        }
    };

    match compile_source(&state, &input.source, &input.edition).await {
        Ok(module) => Response::builder()
            .status(StatusCode::OK)
            .header(header::CONTENT_TYPE, "application/wasm")
            .header("x-ferrum-target", WASI_TARGET)
            .body(Body::from(module))
            .unwrap_or_else(|_| StatusCode::INTERNAL_SERVER_ERROR.into_response()),
        Err(CompileFailure::InvalidSource) => json_error(
            StatusCode::PAYLOAD_TOO_LARGE,
            "source_size",
            "The source request is invalid or exceeds its limit.",
            None,
            None,
            false,
        ),
        Err(CompileFailure::TimedOut) => json_error(
            StatusCode::GATEWAY_TIMEOUT,
            "compile_timeout",
            "Compilation exceeded the configured time limit.",
            None,
            None,
            true,
        ),
        Err(CompileFailure::CompilerUnavailable) => json_error(
            StatusCode::SERVICE_UNAVAILABLE,
            "compiler_unavailable",
            "The self-hosted Rust WASI compiler is unavailable.",
            None,
            None,
            false,
        ),
        Err(CompileFailure::CompilerFailed {
            diagnostics,
            exit_code,
        }) => json_error(
            StatusCode::UNPROCESSABLE_ENTITY,
            "compile_error",
            "rustc rejected the source.",
            Some(diagnostics),
            Some(exit_code),
            false,
        ),
        Err(CompileFailure::ModuleTooLarge) => json_error(
            StatusCode::PAYLOAD_TOO_LARGE,
            "module_too_large",
            "The generated WASI module exceeds the 16 MiB app limit.",
            None,
            None,
            false,
        ),
        Err(CompileFailure::Internal) => json_error(
            StatusCode::INTERNAL_SERVER_ERROR,
            "compiler_internal",
            "The compiler failed internally. No source was logged by Ferrum Forge.",
            None,
            None,
            false,
        ),
    }
}

async fn compile_source(
    state: &AppState,
    source: &str,
    edition: &str,
) -> Result<Vec<u8>, CompileFailure> {
    if source.is_empty() || source.len() > MAX_SOURCE_BYTES || !validate_edition(edition) {
        return Err(CompileFailure::InvalidSource);
    }

    let directory = TempDirBuilder::new()
        .prefix("ferrum-compile-")
        .tempdir()
        .map_err(|_| CompileFailure::Internal)?;
    let source_path = directory.path().join("main.rs");
    let output_path = directory.path().join("main.wasm");
    std::fs::write(&source_path, source.as_bytes()).map_err(|_| CompileFailure::Internal)?;

    let safe_path = state
        .rustc_path
        .parent()
        .map(|parent| format!("{}:/usr/local/bin:/usr/bin:/bin", parent.display()))
        .unwrap_or_else(|| "/usr/local/bin:/usr/bin:/bin".to_owned());
    let mut command = Command::new(state.rustc_path.as_path());
    command
        .arg("--edition")
        .arg(edition)
        .arg("--target")
        .arg(WASI_TARGET)
        .arg("--crate-type")
        .arg("bin")
        .arg("-C")
        .arg("opt-level=s")
        .arg("-C")
        .arg("panic=abort")
        .arg("-C")
        .arg("debuginfo=0")
        .arg("--error-format=json")
        .arg(&source_path)
        .arg("-o")
        .arg(&output_path)
        .current_dir(directory.path())
        .env_clear()
        .env("PATH", safe_path)
        .env("HOME", directory.path())
        .env("TMPDIR", directory.path())
        .env("TMP", directory.path())
        .env("TEMP", directory.path())
        .env("LC_ALL", "C")
        .stdin(Stdio::null())
        .stdout(Stdio::piped())
        .stderr(Stdio::piped())
        .kill_on_drop(true)
        .process_group(0);

    let mut child = command
        .spawn()
        .map_err(|_| CompileFailure::CompilerUnavailable)?;
    let process_group = child.id();
    let stdout = child.stdout.take().ok_or(CompileFailure::Internal)?;
    let stderr = child.stderr.take().ok_or(CompileFailure::Internal)?;
    let stdout_task = tokio::spawn(collect_bounded_output(stdout, MAX_DIAGNOSTIC_BYTES));
    let stderr_task = tokio::spawn(collect_bounded_output(stderr, MAX_DIAGNOSTIC_BYTES));

    let status = match timeout(state.compile_timeout, child.wait()).await {
        Ok(Ok(status)) => status,
        Ok(Err(_)) => {
            terminate_process_group(process_group);
            let _ = child.kill().await;
            let _ = child.wait().await;
            let _ = stdout_task.await;
            let _ = stderr_task.await;
            return Err(CompileFailure::CompilerUnavailable);
        }
        Err(_) => {
            terminate_process_group(process_group);
            let _ = child.kill().await;
            let _ = child.wait().await;
            let _ = stdout_task.await;
            let _ = stderr_task.await;
            return Err(CompileFailure::TimedOut);
        }
    };
    let (stdout, stdout_truncated) = stdout_task
        .await
        .map_err(|_| CompileFailure::Internal)?
        .map_err(|_| CompileFailure::Internal)?;
    let (stderr, stderr_truncated) = stderr_task
        .await
        .map_err(|_| CompileFailure::Internal)?
        .map_err(|_| CompileFailure::Internal)?;

    if !status.success() {
        let (bytes, truncated) = if stderr.is_empty() {
            (stdout, stdout_truncated)
        } else {
            (stderr, stderr_truncated)
        };
        let mut diagnostics = String::from_utf8_lossy(&bytes).into_owned();
        if truncated {
            diagnostics.push_str("\n[diagnostics truncated by self-hosted backend]");
        }
        return Err(CompileFailure::CompilerFailed {
            diagnostics,
            exit_code: status.code().unwrap_or(-1),
        });
    }

    let metadata = std::fs::metadata(&output_path).map_err(|_| CompileFailure::Internal)?;
    if metadata.len() == 0 || metadata.len() > MAX_MODULE_BYTES as u64 {
        return Err(CompileFailure::ModuleTooLarge);
    }
    std::fs::read(&output_path).map_err(|_| CompileFailure::Internal)
}

async fn collect_bounded_output<R>(
    mut reader: R,
    maximum_bytes: usize,
) -> std::io::Result<(Vec<u8>, bool)>
where
    R: AsyncRead + Unpin,
{
    let mut retained = Vec::with_capacity(maximum_bytes.min(64 * 1024));
    let mut buffer = [0_u8; 8 * 1024];
    let mut truncated = false;
    loop {
        let count = reader.read(&mut buffer).await?;
        if count == 0 {
            break;
        }
        let remaining = maximum_bytes.saturating_sub(retained.len());
        let keep = count.min(remaining);
        retained.extend_from_slice(&buffer[..keep]);
        truncated |= keep < count;
    }
    Ok((retained, truncated))
}

fn terminate_process_group(process_group: Option<u32>) {
    if let Some(process_group) = process_group {
        let process_group = process_group as i32;
        // rustc can launch a linker subprocess; kill the isolated process group on timeout.
        unsafe {
            let _ = libc::kill(-process_group, libc::SIGKILL);
        }
    }
}

fn build_router(state: AppState) -> Router {
    Router::new()
        .route("/v1/health", get(health))
        .route("/v1/compile", post(compile))
        .layer(axum::extract::DefaultBodyLimit::max(MAX_REQUEST_BYTES))
        .with_state(state)
}

fn resolve_rustc() -> Result<PathBuf, Box<dyn Error>> {
    if let Some(path) = env::var_os("FERRUM_RUSTC_PATH") {
        return Ok(PathBuf::from(path).canonicalize()?);
    }
    let output = StdCommand::new("rustup")
        .args(["which", "rustc"])
        .output()?;
    if !output.status.success() {
        return Err("rustup could not locate the Rust compiler".into());
    }
    let path = String::from_utf8(output.stdout)?.trim().to_owned();
    Ok(Path::new(&path).canonicalize()?)
}

fn probe_compiler(rustc: &Path) -> Result<(String, ()), Box<dyn Error>> {
    let version = StdCommand::new(rustc).arg("--version").output()?;
    if !version.status.success() {
        return Err("rustc --version failed".into());
    }
    let version = String::from_utf8(version.stdout)?.trim().to_owned();
    let target = StdCommand::new(rustc)
        .args(["--print", "target-libdir", "--target", WASI_TARGET])
        .output()?;
    if !target.status.success() {
        return Err("rustc is missing the wasm32-wasip1 standard library target".into());
    }
    let target_dir = String::from_utf8(target.stdout)?.trim().to_owned();
    if !Path::new(&target_dir).is_dir() {
        return Err("the wasm32-wasip1 target library directory does not exist".into());
    }
    Ok((version, ()))
}

fn compile_timeout() -> Duration {
    let value = env::var("FERRUM_COMPILE_TIMEOUT_SECS")
        .ok()
        .and_then(|text| text.parse::<u64>().ok())
        .unwrap_or(DEFAULT_COMPILE_TIMEOUT_SECS)
        .clamp(1, MAX_COMPILE_TIMEOUT_SECS);
    Duration::from_secs(value)
}

fn harden_parent_process() -> std::io::Result<()> {
    #[cfg(target_os = "linux")]
    // Prevent same-UID compiler children from reading the service process's environment or memory
    // through /proc. The rustc subprocess also receives a deliberately minimal environment.
    unsafe {
        if libc::prctl(libc::PR_SET_DUMPABLE, 0, 0, 0, 0) != 0 {
            return Err(std::io::Error::last_os_error());
        }
    }
    Ok(())
}

#[tokio::main]
async fn main() -> Result<(), Box<dyn Error>> {
    harden_parent_process()?;
    let token = env::var("FERRUM_COMPILER_TOKEN")?;
    if token.len() < MIN_TOKEN_BYTES {
        return Err(
            format!("FERRUM_COMPILER_TOKEN must be at least {MIN_TOKEN_BYTES} bytes").into(),
        );
    }
    let rustc_path = resolve_rustc()?;
    let (rustc_version, ()) = probe_compiler(&rustc_path)?;
    let address = env::var("FERRUM_BIND").unwrap_or_else(|_| "127.0.0.1:8787".to_owned());
    let state = AppState {
        bearer_token: Arc::from(token.into_bytes()),
        rustc_path: Arc::new(rustc_path),
        rustc_version: Arc::from(rustc_version.clone()),
        compile_timeout: compile_timeout(),
        // Serialize compiler use. Each request's temporary source tree is removed before another
        // learner's compile begins, and each job has a private 0700 temp directory.
        compile_slot: Arc::new(Semaphore::new(1)),
    };
    let listener = TcpListener::bind(&address).await?;
    eprintln!(
        "Ferrum self-hosted compiler listening on {address} ({rustc_version}, {WASI_TARGET})"
    );
    axum::serve(listener, build_router(state))
        .with_graceful_shutdown(async {
            let _ = tokio::signal::ctrl_c().await;
        })
        .await?;
    Ok(())
}

#[cfg(test)]
mod tests {
    use super::*;
    use axum::body::{Body, to_bytes};
    use axum::http::Request;
    use tokio::io::AsyncWriteExt;
    use tower::ServiceExt;

    const TEST_TOKEN: &str = "test-token-with-at-least-32-bytes-long";

    fn test_state() -> AppState {
        let rustc_path =
            resolve_rustc().expect("Rust toolchain must be installed for backend tests");
        let (version, ()) =
            probe_compiler(&rustc_path).expect("WASI target must be installed for backend tests");
        AppState {
            bearer_token: Arc::from(TEST_TOKEN.as_bytes()),
            rustc_path: Arc::new(rustc_path),
            rustc_version: Arc::from(version),
            compile_timeout: Duration::from_secs(60),
            compile_slot: Arc::new(Semaphore::new(1)),
        }
    }

    fn compile_request(token: Option<&str>, source: &str) -> Request<Body> {
        let payload = serde_json::json!({"source": source, "edition": "2021"}).to_string();
        let mut request = Request::builder()
            .method("POST")
            .uri("/v1/compile")
            .header(header::CONTENT_TYPE, "application/json");
        if let Some(token) = token {
            request = request.header(header::AUTHORIZATION, format!("Bearer {token}"));
        }
        request.body(Body::from(payload)).expect("test request")
    }

    #[tokio::test]
    async fn rejects_missing_or_invalid_bearer_token_before_compilation() {
        let app = build_router(test_state());
        let response = app
            .oneshot(compile_request(None, "fn main() {}"))
            .await
            .expect("router response");
        assert_eq!(response.status(), StatusCode::UNAUTHORIZED);
    }

    #[tokio::test]
    async fn genuine_rust_source_compiles_to_wasi_module() {
        let app = build_router(test_state());
        let source =
            r#"fn main() { let answer = 6 * 7; println!("ferrum-self-hosted-{answer}"); }"#;
        let response = app
            .oneshot(compile_request(Some(TEST_TOKEN), source))
            .await
            .expect("router response");
        assert_eq!(response.status(), StatusCode::OK);
        assert_eq!(response.headers()[header::CONTENT_TYPE], "application/wasm");
        let bytes = to_bytes(response.into_body(), MAX_MODULE_BYTES)
            .await
            .expect("bounded WASM response");
        assert!(bytes.starts_with(b"\0asm\x01\0\0\0"));
        assert!(bytes.len() < MAX_MODULE_BYTES);
    }

    #[tokio::test]
    async fn returns_real_rust_diagnostics_for_invalid_source() {
        let app = build_router(test_state());
        let response = app
            .oneshot(compile_request(Some(TEST_TOKEN), "fn main( {"))
            .await
            .expect("router response");
        assert_eq!(response.status(), StatusCode::UNPROCESSABLE_ENTITY);
        let bytes = to_bytes(response.into_body(), MAX_DIAGNOSTIC_BYTES * 2)
            .await
            .expect("diagnostics response");
        let text = String::from_utf8(bytes.to_vec()).expect("JSON diagnostics");
        assert!(text.contains("compile_error"));
        assert!(text.contains("error"));
    }

    #[tokio::test]
    async fn bounded_output_collector_drains_pipe_without_retaining_unbounded_bytes() {
        let (mut writer, reader) = tokio::io::duplex(64);
        let collector = tokio::spawn(collect_bounded_output(reader, 128));
        let payload = vec![b'x'; 1024 * 1024];
        writer
            .write_all(&payload)
            .await
            .expect("write compiler output");
        drop(writer);

        let (captured, truncated) = collector
            .await
            .expect("collector task")
            .expect("read compiler output");
        assert_eq!(captured.len(), 128);
        assert!(captured.iter().all(|byte| *byte == b'x'));
        assert!(truncated);
    }
}
