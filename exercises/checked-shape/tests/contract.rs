use checked_shape::{ShapeError, elements};

#[test]
fn scalar_and_unit_axes() {
    assert_eq!(elements(&[]), Ok(1));
    assert_eq!(elements(&[1, 1, 1]), Ok(1));
}

#[test]
fn rectangle_and_volume() {
    assert_eq!(elements(&[2, 3]), Ok(6));
    assert_eq!(elements(&[4, 7, 2]), Ok(56));
}

#[test]
fn rejects_zero_at_any_position() {
    for shape in [[0, 9, 9], [9, 0, 9], [9, 9, 0]] {
        assert_eq!(elements(&shape), Err(ShapeError::ZeroDimension));
    }
}

#[test]
fn never_wraps_an_overflowing_product() {
    assert_eq!(elements(&[u64::MAX, 1]), Ok(u64::MAX));
    assert_eq!(elements(&[u64::MAX, 2]), Err(ShapeError::Overflow));
    assert_eq!(elements(&[1_u64 << 32, 1_u64 << 32]), Err(ShapeError::Overflow));
}

#[test]
fn zero_error_precedes_overflow() {
    assert_eq!(elements(&[u64::MAX, 2, 0]), Err(ShapeError::ZeroDimension));
}
