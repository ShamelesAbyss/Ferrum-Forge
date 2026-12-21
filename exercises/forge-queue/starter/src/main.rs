use forge_queue::{build_plan, Job};

fn main() {
    let targets = [
        Job { name: "render", needs: &["assets", "core"] },
        Job { name: "core", needs: &["types"] },
        Job { name: "test", needs: &["core"] },
        Job { name: "types", needs: &[] },
        Job { name: "assets", needs: &[] },
    ];
    match build_plan(&targets) {
        Ok(order) => println!("Build order: {}", order.join(" -> ")),
        Err(error) => eprintln!("No build order: {error:?}"),
    }
}
