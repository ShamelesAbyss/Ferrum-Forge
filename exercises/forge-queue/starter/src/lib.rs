#[derive(Clone, Copy, Debug, PartialEq, Eq)]
pub struct Job<'a> {
    pub name: &'a str,
    pub needs: &'a [&'a str],
}

#[derive(Debug, PartialEq, Eq)]
pub enum PlanError<'a> {
    EmptyName,
    DuplicateJob(&'a str),
    UnknownDependency { job: &'a str, dependency: &'a str },
    DuplicateDependency { job: &'a str, dependency: &'a str },
    Blocked(Vec<&'a str>),
}

pub fn build_plan<'a>(jobs: &[Job<'a>]) -> Result<Vec<&'a str>, PlanError<'a>> {
    let _ = jobs;
    todo!("implement the build planner")
}
