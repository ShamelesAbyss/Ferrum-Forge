#[derive(Debug, PartialEq, Eq)]
pub enum ShapeError {
    ZeroDimension,
    Overflow,
}

/// Count elements; a scalar is represented by an empty shape.
pub fn elements(_shape: &[u64]) -> Result<u64, ShapeError> {
    todo!("Implement checked shape multiplication")
}
