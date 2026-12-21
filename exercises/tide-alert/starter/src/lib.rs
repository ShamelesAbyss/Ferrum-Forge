use std::io::{self, BufRead};

#[derive(Clone, Copy, Debug, PartialEq, Eq)]
pub struct Sample {
    pub minute: u16,
    pub depth_cm: u16,
}

#[derive(Clone, Copy, Debug, PartialEq, Eq)]
pub enum FaultKind {
    Format,
    Minute,
    Depth,
    OutOfOrder,
}

#[derive(Clone, Copy, Debug, PartialEq, Eq)]
pub enum Transition {
    Opened { minute: u16 },
    Cleared { minute: u16 },
}

#[derive(Clone, Copy, Debug, PartialEq, Eq)]
pub enum Event {
    Transition(Transition),
    Rejected { line: usize, kind: FaultKind },
}

#[derive(Debug, Default, PartialEq, Eq)]
pub struct Summary {
    pub accepted: usize,
    pub rejected: usize,
    pub peak_cm: Option<u16>,
    pub alert_open: bool,
}

pub fn parse_sample(line: &str) -> Result<Sample, FaultKind> {
    let _ = line;
    todo!("checkpoint 1: parse two decimal fields")
}

pub fn inspect(
    input: impl BufRead,
    mut observe: impl FnMut(Event),
) -> io::Result<Summary> {
    let _ = (input, &mut observe);
    todo!("checkpoints 2 and 3: read, validate and update the alarm")
}
