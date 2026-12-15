#[derive(Debug, PartialEq, Eq)]
pub struct BudgetReport {
    pub used: u64,
    pub remaining: u64,
}

#[derive(Debug, PartialEq, Eq)]
pub struct Refusal {
    pub index: usize,
    pub requested: u64,
    pub available: u64,
}

pub fn check_budget(budget: u64, buffers: &[u64]) -> Result<BudgetReport, Refusal> {
    let mut remaining = budget;
    for (index, &requested) in buffers.iter().enumerate() {
        remaining = remaining.checked_sub(requested).ok_or(Refusal {
            index,
            requested,
            available: remaining,
        })?;
    }
    Ok(BudgetReport {
        used: budget - remaining,
        remaining,
    })
}
