use std::fs;

fn main() {
    match fs::read_to_string("/etc/passwd") {
        Ok(_) => {
            eprintln!("unexpected filesystem access");
            std::process::exit(9);
        }
        Err(_) => println!("filesystem-denied"),
    }
}
