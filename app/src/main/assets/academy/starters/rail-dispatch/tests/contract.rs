use rail_dispatch::{Command::*, Dispatch, DispatchError::*};

#[test]
fn empty_board_has_no_entries() {
    let board = Dispatch::default();
    assert_eq!(board.platform_of("M1"), None);
    assert!(board.snapshot().is_empty());
}

#[test]
fn new_arrival_owns_train_id_and_board_is_ordered() {
    let mut board = Dispatch::default();
    {
        let train = String::from("Z1");
        assert_eq!(board.apply(Arrive { train: &train, platform: 4 }), Ok(()));
    }
    assert_eq!(board.apply(Arrive { train: "A2", platform: 3 }), Ok(()));
    assert_eq!(board.snapshot(), vec![("A2".to_owned(), 3), ("Z1".to_owned(), 4)]);
}

#[test]
fn failed_move_keeps_both_platforms_unchanged() {
    let mut board = Dispatch::default();
    board.apply(Arrive { train: "A", platform: 1 }).unwrap();
    board.apply(Arrive { train: "B", platform: 6 }).unwrap();
    let before = board.snapshot();
    assert_eq!(board.apply(Move { train: "A", platform: 6 }), Err(Occupied));
    assert_eq!(board.snapshot(), before);
    assert_eq!(board.apply(Depart { train: "B" }), Ok(()));
    assert_eq!(board.apply(Move { train: "A", platform: 6 }), Ok(()));
    assert_eq!(board.snapshot(), vec![("A".to_owned(), 6)]);
}

#[test]
fn invalid_commands_do_not_partially_apply() {
    let mut board = Dispatch::default();
    board.apply(Arrive { train: "A", platform: 1 }).unwrap();
    let before = board.snapshot();
    assert_eq!(board.apply(Arrive { train: "?", platform: 0 }), Err(InvalidTrain));
    assert_eq!(board.apply(Move { train: "Z", platform: 0 }), Err(InvalidPlatform));
    assert_eq!(board.apply(Arrive { train: "a", platform: 3 }), Err(InvalidTrain));
    assert_eq!(board.apply(Arrive { train: "A", platform: 3 }), Err(AlreadyPresent));
    assert_eq!(board.apply(Arrive { train: "B", platform: 1 }), Err(Occupied));
    assert_eq!(board.apply(Move { train: "Z", platform: 1 }), Err(UnknownTrain));
    assert_eq!(board.apply(Depart { train: "Z" }), Err(UnknownTrain));
    assert_eq!(board.apply(Move { train: "A", platform: 1 }), Ok(()));
    assert_eq!(board.snapshot(), before);
}

#[test]
fn deterministic_replay_preserves_unique_platforms() {
    let script = [
        Arrive { train: "T2", platform: 1 },
        Arrive { train: "T1", platform: 2 },
        Move { train: "T2", platform: 2 },
        Depart { train: "T1" },
        Move { train: "T2", platform: 2 },
    ];
    let mut a = Dispatch::default();
    let mut b = Dispatch::default();
    for command in script {
        assert_eq!(a.apply(command), b.apply(command));
        assert_eq!(a.snapshot(), b.snapshot());
        let positions = a.snapshot();
        let unique: std::collections::BTreeSet<_> = positions.iter().map(|(_, p)| p).collect();
        assert_eq!(positions.len(), unique.len());
    }
    assert_eq!(a.platform_of("T2"), Some(2));
}
