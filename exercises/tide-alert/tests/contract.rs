use std::io::{self, BufReader, Cursor, Read};
use tide_alert::{
    inspect, parse_sample, Event::{Rejected, Transition as Change},
    FaultKind::{Depth, Format, Minute, OutOfOrder}, Sample, Summary,
    Transition::{Cleared, Opened},
};

#[test]
fn strict_decimal_ranges_and_error_priority() {
    assert_eq!(parse_sample(" 0 , 3000 "), Ok(Sample { minute: 0, depth_cm: 3000 }));
    assert_eq!(parse_sample("bad,3,extra"), Err(Format));
    assert_eq!(parse_sample("1439"), Err(Format));
    assert_eq!(parse_sample("1440,nope"), Err(Minute));
    assert_eq!(parse_sample("+3,0"), Err(Minute));
    assert_eq!(parse_sample("1,3001"), Err(Depth));
    assert_eq!(parse_sample("1,3e2"), Err(Depth));
    assert_eq!(parse_sample("1,３"), Err(Depth));
    assert_eq!(parse_sample("1,"), Err(Depth));
}

#[test]
fn inclusive_thresholds_and_no_chatter_between_them() {
    let mut events = Vec::new();
    let report = inspect(Cursor::new(b"0,119\n1,120\n2,105\n3,121\n4,101\n5,100\n6,101"), |x| events.push(x)).unwrap();
    assert_eq!(events, vec![Change(Opened { minute: 1 }), Change(Cleared { minute: 5 })]);
    assert_eq!(report, Summary { accepted: 7, rejected: 0, peak_cm: Some(121), alert_open: false });
}

#[test]
fn malformed_rows_are_visible_and_never_advance_state() {
    let mut events = Vec::new();
    let report = inspect(Cursor::new(b"1,120\r\n\r\n3,99999\r\n2,130\r\n2,0\r\n1,0\r\n4,110"), |x| events.push(x)).unwrap();
    assert_eq!(events, vec![
        Change(Opened { minute: 1 }),
        Rejected { line: 3, kind: Depth },
        Rejected { line: 5, kind: OutOfOrder },
        Rejected { line: 6, kind: OutOfOrder },
    ]);
    assert_eq!(report, Summary { accepted: 3, rejected: 3, peak_cm: Some(130), alert_open: true });
}

#[test]
fn empty_or_white_space_input_has_no_peak() {
    assert_eq!(inspect(Cursor::new(b" \n\t"), |_| panic!("unexpected event")).unwrap(), Summary::default());
}

#[test]
fn transport_errors_are_not_parsing_faults() {
    struct Broken;
    impl Read for Broken {
        fn read(&mut self, _buf: &mut [u8]) -> io::Result<usize> {
            Err(io::Error::new(io::ErrorKind::PermissionDenied, "test input is unavailable"))
        }
    }
    assert_eq!(
        inspect(BufReader::new(Broken), |_| panic!("unexpected event")).unwrap_err().kind(),
        io::ErrorKind::PermissionDenied
    );
}
