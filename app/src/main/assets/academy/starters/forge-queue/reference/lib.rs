use std::collections::{BTreeMap, BTreeSet};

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
    let mut pending = BTreeMap::new();
    for job in jobs {
        if job.name.trim().is_empty() {
            return Err(PlanError::EmptyName);
        }
        if pending.insert(job.name, job.needs.len()).is_some() {
            return Err(PlanError::DuplicateJob(job.name));
        }
    }

    let mut dependents: BTreeMap<&str, Vec<&str>> = BTreeMap::new();
    for job in jobs {
        let mut seen = BTreeSet::new();
        for &dependency in job.needs {
            if !pending.contains_key(dependency) {
                return Err(PlanError::UnknownDependency { job: job.name, dependency });
            }
            if !seen.insert(dependency) {
                return Err(PlanError::DuplicateDependency { job: job.name, dependency });
            }
            dependents.entry(dependency).or_default().push(job.name);
        }
    }

    let mut ready: BTreeSet<_> = pending.iter()
        .filter_map(|(&job, &remaining)| (remaining == 0).then_some(job))
        .collect();
    let mut output = Vec::with_capacity(jobs.len());
    while let Some(job) = ready.pop_first() {
        output.push(job);
        if let Some(children) = dependents.get(job) {
            for child in children {
                if let Some(remaining) = pending.get_mut(child) {
                    *remaining -= 1;
                    if *remaining == 0 {
                        ready.insert(*child);
                    }
                }
            }
        }
    }

    if output.len() == jobs.len() {
        Ok(output)
    } else {
        Err(PlanError::Blocked(pending.into_iter()
            .filter_map(|(job, remaining)| (remaining != 0).then_some(job))
            .collect()))
    }
}
