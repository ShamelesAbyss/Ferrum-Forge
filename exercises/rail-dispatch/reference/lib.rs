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
        self.trains.iter().map(|(id, &platform)| (id.clone(), platform)).collect()
    }

    pub fn apply(&mut self, command: Command<'_>) -> Result<(), DispatchError> {
        use Command::*;
        use DispatchError::*;

        let (train, target) = match command {
            Arrive { train, platform } | Move { train, platform } => (train, Some(platform)),
            Depart { train } => (train, None),
        };
        if train.is_empty() || !train.bytes().all(|b| b.is_ascii_uppercase() || b.is_ascii_digit()) {
            return Err(InvalidTrain);
        }
        if target.is_some_and(|platform| !(1..=6).contains(&platform)) {
            return Err(InvalidPlatform);
        }
        match (command, self.platform_of(train)) {
            (Arrive { .. }, Some(_)) => return Err(AlreadyPresent),
            (Move { .. } | Depart { .. }, None) => return Err(UnknownTrain),
            (Move { platform, .. }, Some(current)) if platform == current => return Ok(()),
            _ => {}
        }
        match target {
            Some(platform) => {
                if self.trains.values().any(|&occupied| occupied == platform) {
                    return Err(Occupied);
                }
                if let Some(current) = self.trains.get_mut(train) {
                    *current = platform;
                } else {
                    self.trains.insert(train.to_owned(), platform);
                }
            }
            None => {
                self.trains.remove(train);
            }
        }
        Ok(())
    }
}
