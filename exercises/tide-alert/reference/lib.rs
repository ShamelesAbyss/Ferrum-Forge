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
    let (minute, depth) = line.split_once(',').ok_or(FaultKind::Format)?;
    if depth.contains(',') {
        return Err(FaultKind::Format);
    }
    fn decimal(input: &str, max: u16) -> Option<u16> {
        let field = input.trim();
        if field.is_empty() || !field.bytes().all(|b| b.is_ascii_digit()) {
            return None;
        }
        field.parse::<u16>().ok().filter(|&value| value <= max)
    }
    Ok(Sample {
        minute: decimal(minute, 1439).ok_or(FaultKind::Minute)?,
        depth_cm: decimal(depth, 3000).ok_or(FaultKind::Depth)?,
    })
}

pub fn inspect(input: impl BufRead, mut observe: impl FnMut(Event)) -> io::Result<Summary> {
    let mut summary = Summary::default();
    let mut last_minute = None;
    for (offset, raw) in input.lines().enumerate() {
        let raw = raw?;
        if raw.trim().is_empty() {
            continue;
        }
        let parsed = parse_sample(&raw).and_then(|sample| {
            if last_minute.is_some_and(|minute| sample.minute <= minute) {
                Err(FaultKind::OutOfOrder)
            } else {
                Ok(sample)
            }
        });
        let sample = match parsed {
            Ok(sample) => sample,
            Err(kind) => {
                summary.rejected += 1;
                observe(Event::Rejected { line: offset + 1, kind });
                continue;
            }
        };
        last_minute = Some(sample.minute);
        summary.accepted += 1;
        summary.peak_cm = Some(summary.peak_cm.map_or(sample.depth_cm, |v| v.max(sample.depth_cm)));
        let transition = match (summary.alert_open, sample.depth_cm) {
            (false, 120..) => Some(Transition::Opened { minute: sample.minute }),
            (true, ..=100) => Some(Transition::Cleared { minute: sample.minute }),
            _ => None,
        };
        if let Some(event) = transition {
            summary.alert_open = matches!(event, Transition::Opened { .. });
            observe(Event::Transition(event));
        }
    }
    Ok(summary)
}
