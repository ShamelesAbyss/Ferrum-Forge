#[derive(Debug, PartialEq, Eq)]
pub enum ShapeError {
    ZeroDimension,
    Overflow,
}

/// Count elements without wrapping or treating zero as an allowed dimension.
pub fn elements(shape: &[u64]) -> Result<u64, ShapeError> {
    if shape.contains(&0) {
        return Err(ShapeError::ZeroDimension);
    }
    shape.iter().try_fold(1_u64, |product, &dimension| {
        product.checked_mul(dimension).ok_or(ShapeError::Overflow)
    })
}
