use rail_dispatch::{Command, Dispatch};

fn main() {
    let mut board = Dispatch::default();
    for command in [
        Command::Arrive { train: "B20", platform: 1 },
        Command::Arrive { train: "A11", platform: 2 },
        Command::Move { train: "B20", platform: 2 },
        Command::Depart { train: "A11" },
        Command::Move { train: "B20", platform: 2 },
    ] {
        println!("{command:?}: {:?}", board.apply(command));
    }
    println!("Board: {:?}", board.snapshot());
}
