use std::collections::BTreeMap;

#[derive(Clone, Copy, Debug, PartialEq, Eq)]
pub enum Command<'a> {
    Arrive { train: &'a str, platform: u8 },
    Move { train: &'a str, platform: u8 },
    Depart { train: &'a str },
}

#[derive(Clone, Copy, Debug, PartialEq, Eq)]
pub enum DispatchError {
    InvalidTrain,
    InvalidPlatform,
    AlreadyPresent,
    UnknownTrain,
    Occupied,
}

#[derive(Debug, Default)]
pub struct Dispatch {
    trains: BTreeMap<String, u8>,
}

impl Dispatch {
    pub fn platform_of(&self, train: &str) -> Option<u8> {
        self.trains.get(train).copied()
    }

    pub fn snapshot(&self) -> Vec<(String, u8)> {
        // Checkpoint 1: iterate in deterministic train ID order.
        Vec::new()
    }

    pub fn apply(&mut self, command: Command<'_>) -> Result<(), DispatchError> {
        // Checkpoints 2–4: validate everything before any mutation.
        let _ = command;
        todo!("implement dispatch")
    }
}
