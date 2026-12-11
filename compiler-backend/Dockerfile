FROM rust:1.97.1-slim-bookworm AS build
WORKDIR /build
RUN rustup target add wasm32-wasip1
COPY Cargo.toml Cargo.lock ./
COPY src ./src
RUN cargo build --release --locked

FROM rust:1.97.1-slim-bookworm AS runtime
RUN rustup target add wasm32-wasip1 \
    && groupadd --gid 10001 ferrum \
    && useradd --uid 10001 --gid 10001 --no-create-home --shell /usr/sbin/nologin ferrum
WORKDIR /app
COPY --from=build /build/target/release/ferrum-compiler-backend /usr/local/bin/ferrum-compiler-backend
ENV FERRUM_BIND=0.0.0.0:8787
USER 10001:10001
EXPOSE 8787
ENTRYPOINT ["/usr/local/bin/ferrum-compiler-backend"]
