use forge_queue::{build_plan, Job, PlanError};

#[test]
fn empty_plan_is_valid() {
    assert_eq!(build_plan(&[]), Ok(vec![]));
}

#[test]
fn diamond_dependencies_finish_in_the_same_order_regardless_of_input_order() {
    let jobs = [
        Job { name: "assemble", needs: &["test", "render"] },
        Job { name: "test", needs: &["core"] },
        Job { name: "core", needs: &[] },
        Job { name: "render", needs: &["core"] },
    ];
    let reverse = [jobs[3], jobs[2], jobs[1], jobs[0]];
    let expected = Ok(vec!["core", "render", "test", "assemble"]);
    assert_eq!(build_plan(&jobs), expected);
    assert_eq!(build_plan(&reverse), expected);
}

#[test]
fn a_newly_ready_job_participates_in_lexical_order_immediately() {
    let jobs = [
        Job { name: "z", needs: &[] },
        Job { name: "a", needs: &["b"] },
        Job { name: "b", needs: &[] },
    ];
    assert_eq!(build_plan(&jobs), Ok(vec!["b", "a", "z"]));
}

#[test]
fn validation_precedes_planning_even_with_a_cycle() {
    let duplicate = [Job { name: "a", needs: &[] }; 2];
    assert_eq!(build_plan(&duplicate), Err(PlanError::DuplicateJob("a")));
    let blank = [Job { name: " ", needs: &[] }];
    assert_eq!(build_plan(&blank), Err(PlanError::EmptyName));
    let unknown = [Job { name: "a", needs: &["a"] }, Job { name: "b", needs: &["x"] }];
    assert_eq!(build_plan(&unknown), Err(PlanError::UnknownDependency { job: "b", dependency: "x" }));
    let repeat = [Job { name: "a", needs: &["a", "a"] }];
    assert_eq!(build_plan(&repeat), Err(PlanError::DuplicateDependency { job: "a", dependency: "a" }));
}

#[test]
fn cycle_reports_blocked_targets_without_mislabeling_their_roles() {
    let jobs = [
        Job { name: "diagnostics", needs: &["core"] },
        Job { name: "core", needs: &["ui"] },
        Job { name: "ui", needs: &["core"] },
        Job { name: "independent", needs: &[] },
        Job { name: "self", needs: &["self"] },
    ];
    assert_eq!(
        build_plan(&jobs),
        Err(PlanError::Blocked(vec!["core", "diagnostics", "self", "ui"]))
    );
}
