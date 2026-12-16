#[derive(Debug, Clone, Copy, Eq, PartialEq)]
pub enum Severity { Info, Warn, Error }

#[derive(Debug, Eq, PartialEq)]
pub struct Record<'a> {
    pub timestamp: &'a str,
    pub severity: Severity,
    pub component: &'a str,
    pub message: &'a str,
}

#[derive(Debug, Eq, PartialEq)]
pub struct Malformed;

#[derive(Debug, Default, Eq, PartialEq)]
pub struct Report<'a> {
    pub records: Vec<Record<'a>>,
    pub malformed_lines: Vec<usize>,
}

#[derive(Debug, Default, Eq, PartialEq)]
pub struct Counts {
    pub info: usize,
    pub warn: usize,
    pub error: usize,
}

pub fn parse_line(_line: &str) -> Result<Record<'_>, Malformed> {
    // Stage 1: split only at the first three pipes and validate the fields.
    Err(Malformed)
}

pub fn inspect(_input: &str) -> Report<'_> {
    // Stage 2: retain valid records and original one-based malformed line numbers.
    Report::default()
}

pub fn filter<'r, 'a>(
    _records: &'r [Record<'a>], _severity: Severity, _term: Option<&str>,
) -> Vec<&'r Record<'a>> {
    // Stage 3: select matching records without altering their order or contents.
    Vec::new()
}

pub fn counts(_records: &[Record<'_>]) -> Counts {
    // Stage 3: tally all valid records supplied to this function.
    Counts::default()
}
