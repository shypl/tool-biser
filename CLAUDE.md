# tool-biser

Kotlin/JVM binary serializer (`org.shypl.tool.biser`) over `tool-io` buffers. Data is always read back by biser itself, mirroring how it was written.

## Commands
- **Tests**: `./gradlew test --offline` (dependencies `tool-lang`/`tool-io` `2.0.0-SNAPSHOT` come from `mavenLocal`/nexus).
- **Local snapshot of a dependency**: `./gradlew publishToMavenLocal -Prelease.scope=major -Prelease.stage=SNAPSHOT` in its project; plain `publishToMavenLocal` publishes a Nebula-inferred `*-dev.*` version instead.

## Wire format
- The format is shared with other biser implementations: never change the encoding of existing types.
- `Int`/`Long` use a compact variable-length encoding tuned for small non-negative numbers; the `0xFE` prefix is followed by 4 bytes for `Int` and 8 bytes for `Long`, so the two are not interchangeable.
- `writeDateTime` stores `Instant.epochSeconds` only (sub-second part is dropped).
- `List<Boolean>` is bit-packed (LSB first, zero padding) only when the encoder/decoder equals `Encoders.BOOLEAN`/`Decoders.BOOLEAN` (checked with `==`, constant on the left); other encoders write one byte per element. Writer and reader must pick the format the same way for `Collection` and `Array` variants.
- Strings are strict UTF-8: unpaired surrogates fail on write, malformed sequences fail on read. JDK fast path is used; the strict codec runs only when the string has surrogates (write) or the decoded string contains U+FFFD (read), because JDK silently substitutes `?`/U+FFFD.

## Conventions
- Every error leaving biser is a `BiserException` (`BiserReadException`/`BiserWriteException` subtrees); `tool-io` buffer exceptions are wrapped in `ByteBufferBiser*`. No `require`/`check`.
- After a read error the data is considered corrupted; the reader does not need to stay consistent.
- Sizes come from the network: check `readableSize` before allocating arrays (exact minimum byte count per element type), cap preallocation of generic lists/maps by `readableSize`.
- `ensureWrite` hints in `ByteBufferBiserWriter` use the minimal estimate (1 byte per number) on purpose.
- `decodeBiser` requires all bytes to be consumed.
- Primitive lists from `readList` are read-only `tool-lang` `*ArrayList`, never `Mutable*ArrayList`.
