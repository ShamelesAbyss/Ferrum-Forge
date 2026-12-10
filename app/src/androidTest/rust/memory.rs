fn main() {
    let mut bytes = Vec::with_capacity(32 * 1024 * 1024);
    bytes.resize(32 * 1024 * 1024, 0x5a);
    std::hint::black_box(bytes);
}
