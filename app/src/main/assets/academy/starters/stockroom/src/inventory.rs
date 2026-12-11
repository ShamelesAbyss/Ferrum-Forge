pub struct Stock {
    units: u32,
}

impl Stock {
    pub fn new(units: u32) -> Self {
        Self { units }
    }

    pub fn remove(&mut self, amount: u32) -> Result<u32, &'static str> {
        let left = self.units.checked_sub(amount).ok_or("not enough stock")?;
        self.units = left;
        Ok(left)
    }

    // Your turn: implement a restock method using checked_add.
}

#[cfg(test)]
mod tests {
    use super::Stock;

    #[test]
    fn rejected_shipment_leaves_stock_unchanged() {
        let mut stock = Stock::new(5);
        assert!(stock.remove(6).is_err());
        assert_eq!(stock.remove(5), Ok(0));
    }
}
