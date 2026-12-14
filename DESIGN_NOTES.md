# Design notes and deviations (Module 1 spec -> MARS LE)

## Mapping

| Folio16 | In MARS LE |
|---|---|
| Registers B0-B7 | `$t0`-`$t7` (register numbers 8-15). Any other register is a runtime error. |
| Zero flag / Negative flag | HI (33) / LO (34). They reset with the registers. |
| Program memory | The MARS text segment |
| Data memory (256 words) | `Memory.dataSegmentBaseAddress` + 4 x index |
| 16-bit word | The low 16 bits of each 32-bit MARS word; the top 16 bits are always `1111 1100 0000 0000` (`0xFC00`) so no Folio16 word matches a MIPS instruction |
| Binary encoding | Same 4-bit opcode layouts as Module 1 (see below) |

Layouts (low 16 bits): `note 0001 fff sssssssss`; R-type `op fff sss ttt 000` with op 0010 bind,
0011 tear, 0101 match, 0110 merge, 0111 diff; `append 0100 fff sss tttttt`;
`borrow/shelve 1000/1001 fff 0 ssssssss`; `turn/blank/overdue 1010/1011/1100 + 12-bit address`;
`read/readtext 1101 fff 0/1 00000000`; `write/writetext 1110 fff 0/1 00000000`; `close 1111 + 0s`.
`tests/valid/encoding_all.hex` pins all 15 words.

## Deviations, and why

1. **Word size.** MARS words are 32 bits. Folio words sit in the low half under a fixed `0xFC00` prefix. Arithmetic still wraps at 16 bits (`value()` / `store()` sign-extend).
2. **Registers named `$t0`-`$t7`** because MARS's tokenizer only recognizes MARS register names.
3. **Comments use `#`, not `;`.** MARS strips comments before the language sees them. Labels are `name:`, case-sensitive; mnemonics are case-insensitive (MARS behavior, same as the spec).
4. **No TEXT operand.** `write $t1, TEXT` became `writetext $t1`; `read ..., TEXT` became `readtext`. Mnemonic examples fix the operand count, so a mode operand would need a different design. Behavior is the same.
5. **Jump targets are labels only**, not numeric addresses. The 12-bit field holds the low 12 bits of the word address, equal to the instruction index only with the default text base and fewer than 4096 instructions (`program_4096` tests the limit).
6. **Assembler error messages are MARS's own**, not the Module 1 wording (for unknown instruction, bad register, undefined/duplicate label, bad number, operand count). Tests check that MARS reports the error at the right line/column.
7. **Range errors.** MARS only knows each operand's *type* from the example string: `note` accepts -32768..32767 when assembling, `borrow/shelve` accept 0..65535 (a negative address is rejected when assembling). The stricter Folio ranges (note -256..255, append -32..31, shelf 0..255) are **runtime** errors, raised only if the instruction executes.
   - Why `100` is the borrow/shelve example: an example of `12` made MARS accept only 0..31.
8. **Runtime messages** use the form `op: problem` (`note: immediate 300 out of range (-256 to 255)`, `read: invalid input 'abc'`, `read: end of input`, ...), shown by MARS in its error output.
9. **Input.** `read` follows MARS number parsing (so `+5` is accepted; values outside 16 bits are rejected). In command-line MARS, `readtext` reads a whole line and takes its first character; a blank line is an error.
10. **Running off the end** stops quietly (MARS behavior); the Module 1 "ran past the end" error does not exist. **No illegal-instruction errors**: words that decode to nothing are not instructions.
11. **Step limit** is MARS's max-steps option (the stand-in test uses 100000), not a Folio16 setting.
12. **Data memory** starts at the data-segment base, so a program's own `.data` would overlap it. Folio16 programs have no `.data`.

## Other decisions

- Flags live in HI/LO (not Java fields) so Reset and Step Back keep them consistent.
- No lambdas, to match the sample's Java style.
- `CheckEncodings` exists because the DragonBall sample's encodings overlap MIPS ones; see `CHECKLIST.md`.
