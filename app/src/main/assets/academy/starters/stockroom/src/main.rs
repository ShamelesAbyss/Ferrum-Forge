mod inventory;

fn main() {
    let mut stock = inventory::Stock::new(5);
    match stock.remove(3) {
        Ok(remaining) => println!("Remaining: {remaining}"),
        Err(error) => println!("Shipment rejected: {error}"),
    }
}
