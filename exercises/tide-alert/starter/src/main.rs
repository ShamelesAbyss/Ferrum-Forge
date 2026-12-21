use std::io;
use tide_alert::{inspect, Event, Transition};

fn main() -> io::Result<()> {
    let stdin = io::stdin();
    let summary = inspect(stdin.lock(), |event| match event {
        Event::Transition(Transition::Opened { minute }) => println!("opened at minute {minute}"),
        Event::Transition(Transition::Cleared { minute }) => println!("cleared at minute {minute}"),
        Event::Rejected { line, kind } => eprintln!("line {line}: {kind:?}"),
    })?;
    println!(
        "{} accepted, {} rejected, peak={:?}, alert_open={}",
        summary.accepted, summary.rejected, summary.peak_cm, summary.alert_open
    );
    Ok(())
}
