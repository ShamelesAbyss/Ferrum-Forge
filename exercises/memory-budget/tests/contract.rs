use memory_budget::{BudgetReport, Refusal, check_budget};

#[test]
fn empty_preserves_budget() {
    assert_eq!(
        check_budget(15, &[]),
        Ok(BudgetReport {
            used: 0,
            remaining: 15
        })
    );
}

#[test]
fn totals_and_remainder() {
    assert_eq!(
        check_budget(10, &[3, 0, 4]),
        Ok(BudgetReport {
            used: 7,
            remaining: 3
        })
    );
}

#[test]
fn exact_fit_and_zero_budget() {
    assert_eq!(
        check_budget(10, &[6, 4, 0]),
        Ok(BudgetReport {
            used: 10,
            remaining: 0
        })
    );
    assert_eq!(
        check_budget(0, &[0]),
        Ok(BudgetReport {
            used: 0,
            remaining: 0
        })
    );
}

#[test]
fn first_refusal_in_order() {
    assert_eq!(
        check_budget(10, &[6, 5, 99]),
        Err(Refusal {
            index: 1,
            requested: 5,
            available: 4
        })
    );
    assert_eq!(
        check_budget(0, &[1]),
        Err(Refusal {
            index: 0,
            requested: 1,
            available: 0
        })
    );
}

#[test]
fn would_be_sum_overflow_is_a_refusal() {
    assert_eq!(
        check_budget(u64::MAX, &[u64::MAX - 1, 2]),
        Err(Refusal {
            index: 1,
            requested: 2,
            available: 1
        })
    );
}
