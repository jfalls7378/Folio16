# Folio16 for MARS LE (Module 2: Working Implementation)

Folio16 is a small 16-bit, library-themed register machine. Here it is implemented as a
**MARS LE custom language**: one Java class, `Folio16Assembly`, that extends `CustomAssembly`
(the same pattern as the `DragonBallAssembly` sample). MARS LE then assembles, encodes and runs
Folio16 programs.

> **Read this first.** The real MARS LE source and its `LanguageLoader` were not available to
> me. Everything here was tested on stock MARS 4.5 (built from source) with your
> `CustomAssembly.java` and a small stand-in loader (`standin/`). Folio16Assembly follows the
> DragonBall sample's pattern, but **run the tests on your real MARS LE** (steps below) before you hand in.

## What is here

| Path | Purpose |
|---|---|
| `Folio16Assembly.java` | The language: 17 instructions, flags, memory, I/O, runtime errors |
| `examples/` | Five programs with expected output; the two nontrivial demos are `gcd` and `fib_overflow` |
| `tests/valid`, `tests/assembler`, `tests/runtime` | 50 automated tests (17 valid, 9 assembler errors, 19 runtime errors, 5 examples) |
| `tools/RunTests.java` | Test runner (works with any way of launching MARS) |
| `tools/CheckEncodings.java` | Checks that every mask is well formed and overlaps nothing |
| `results/` | Output of the last run (`test-results.txt`, `example-outputs.txt`) |
| `docs/` | `DESIGN_NOTES.md`, `DEMO.md`, `PROGRESS_REPORT.md`, `CHECKLIST.md` |
| `standin/` | The stand-in loader I used for testing (not part of the deliverable language) |
| `build_and_test.sh` | One-step build, encoding check and test run on the stand-in |

## Install into MARS LE

1. Copy `Folio16Assembly.java` into `mars/mips/instructions/customlangs/` of your MARS LE source.
2. Build MARS LE the way its instructions say (this adds the class).
3. Start MARS LE and choose **Folio16** in the language dropdown.
4. Open a program from `examples/`, Assemble (F3), Run (F5). Output appears in the Run I/O pane.
   The flags are visible in the register window as **HI** (Zero) and **LO** (Negative);
   the bookmarks B0-B7 are **$t0-$t7**.

## Run the automated tests

You need a JDK and MARS LE launchable from the command line.

```
javac -cp <MARS LE classes> -d build/classes tools/*.java
java -cp <MARS LE classes>:build/classes CheckEncodings mars.mips.instructions.customlangs.Folio16Assembly
java -cp build/classes RunTests --cmd "<your MARS LE launch command>"
```

The launch command is whatever starts MARS in command-line mode with Folio16 selected, for
example `java -jar MarsLE.jar` plus its language option. The runner appends
`nc me [max steps] [dump .text HexText file] program.asm` and compares stdout/stderr to the
`.out` / `.err` files. It writes `results/test-results.txt`. On a failure, run one test with
`--only NAME`. **If your MARS LE has a different way of choosing the language, only the
`--cmd` value changes.**

On the stand-in (what I used): `./build_and_test.sh <dir containing mars/>`. Result: 50 passed, 0 failed.

## Language summary

Registers B0-B7 = `$t0`-`$t7`. Operands: `$t1,$t2` registers, decimal/`0x` hex/`'c'` constants, labels. `#` starts a comment.

| Instruction | Meaning |
|---|---|
| `note $t1,imm` | B = imm (-256..255) |
| `bind / tear / match / merge / diff $d,$a,$b` | add / subtract / and / or / xor |
| `append $d,$a,imm` | B = A + imm (-32..31) |
| `borrow $d,addr` / `shelve $s,addr` | load / store data memory word (0..255) |
| `turn / blank / overdue label` | jump / jump if Zero / jump if Negative |
| `read / readtext $d` | read a number / one character |
| `write / writetext $s` | print a number with newline / one character |
| `close` | stop |

Arithmetic wraps to 16 bits. `bind, tear, match, merge, diff, append` set the flags; the others leave them.
Full rules and deviations from the Module 1 spec: `docs/DESIGN_NOTES.md`.

## Acknowledgments

Starter pattern: `DragonBallAssembly.java` and `CustomAssembly.java` (course-provided).
MARS is by Pete Sanderson and Kenneth Vollmar (Missouri State University). The design and code
were written with AI assistance (Claude, Anthropic). **Adjust this statement to your course's
collaboration and AI policy before submitting.**

## The two demonstration programs (Final project)

| Program | Input | Expected | Actual |
|---|---|---|---|
| `examples/gcd.asm` (Euclid by subtraction) | 48, 18 | 6 | 6 |
| `examples/fib_overflow.asm` (Fibonacci until 16-bit wrap) | none | 0 1 1 2 ... 10946 17711 -19168 (24 lines) | identical |

Run one: `java -Dmars.customlang=mars.mips.instructions.customlangs.Folio16Assembly -cp <classes> Mars nc me examples/gcd.asm < examples/gcd.in`
(or the equivalent launch for your MARS LE). Recorded results: `results/example-outputs.txt`. Demo video: `docs/folio16_demo.mp4`; narration: `docs/DEMO_SCRIPT.md`.
