// Maintainer verification fixture; not included in the project export.
pub fn parse_line(line: &str) -> Result<Record<'_>, Malformed> {
    let mut fields = line.splitn(4, '|').map(str::trim);
    let timestamp = fields.next().filter(|value| !value.is_empty()).ok_or(Malformed)?;
    let severity = match fields.next() {
        Some("INFO") => Severity::Info,
        Some("WARN") => Severity::Warn,
        Some("ERROR") => Severity::Error,
        _ => return Err(Malformed),
    };
    let component = fields.next().filter(|value| !value.is_empty()).ok_or(Malformed)?;
    let message = fields.next().filter(|value| !value.is_empty()).ok_or(Malformed)?;
    Ok(Record { timestamp, severity, component, message })
}

pub fn inspect(input: &str) -> Report<'_> {
    let mut report = Report::default();
    for (i, line) in input.lines().enumerate() {
        match parse_line(line) {
            Ok(record) => report.records.push(record),
            Err(_) => report.malformed_lines.push(i + 1),
        }
    }
    report
}

pub fn filter<'r, 'a>(
    records: &'r [Record<'a>], severity: Severity, term: Option<&str>,
) -> Vec<&'r Record<'a>> {
    let term = term.map(str::to_ascii_lowercase);
    records.iter().filter(|record| {
        record.severity == severity && term.as_ref().is_none_or(|term| {
            record.message.to_ascii_lowercase().contains(term.as_str())
        })
    }).collect()
}

pub fn counts(records: &[Record<'_>]) -> Counts {
    let mut totals = Counts::default();
    for record in records {
        match record.severity {
            Severity::Info => totals.info += 1,
            Severity::Warn => totals.warn += 1,
            Severity::Error => totals.error += 1,
        }
    }
    totals
}
