use log_inspector::{Counts, Severity, counts, filter, inspect, parse_line};

const SAMPLE: &str = include_str!("../sample.log");

#[test]
fn stage1_trim_fields_and_preserve_pipes_in_message() {
    let record = parse_line(" 08:11 | WARN | parser | Disk | Queue backlog  ").unwrap();
    assert_eq!(record.timestamp, "08:11");
    assert_eq!(record.severity, Severity::Warn);
    assert_eq!(record.component, "parser");
    assert_eq!(record.message, "Disk | Queue backlog");
}

#[test]
fn stage1_reject_unknown_severity_and_empty_fields() {
    for line in [
        "08:11|warn|parse|late", "08:11|ERROR|parse",
        "08:11|ERROR|  |late", "08:11|INFO|x| ",
        " |INFO|x|msg", "08:11||x|msg",
    ] {
        assert!(parse_line(line).is_err(), "unexpectedly accepted {line:?}");
    }
}

#[test]
fn stage2_preserve_order_and_original_line_numbers() {
    let report = inspect(SAMPLE);
    assert_eq!(report.malformed_lines, [2, 3, 5]);
    let times: Vec<_> = report.records.iter().map(|record| record.timestamp).collect();
    assert_eq!(times, ["08:10", "08:11", "08:13", "08:14"]);
    assert!(inspect("").records.is_empty());
    assert!(inspect("").malformed_lines.is_empty());
}

#[test]
fn stage3_filter_message_only_and_in_source_order() {
    let report = inspect(SAMPLE);
    let selected = filter(&report.records, Severity::Warn, Some("DISK"));
    let times: Vec<_> = selected.iter().map(|record| record.timestamp).collect();
    assert_eq!(times, ["08:11", "08:13"]);
    assert!(filter(&report.records, Severity::Warn, Some("parser")).is_empty());
    assert_eq!(filter(&report.records, Severity::Error, None).len(), 1);
    assert_eq!(report.records.len(), 4);
}

#[test]
fn stage3_count_duplicate_severities() {
    let report = inspect(SAMPLE);
    assert_eq!(counts(&report.records), Counts { info: 1, warn: 2, error: 1 });
    assert_eq!(counts(&[]), Counts::default());
}
