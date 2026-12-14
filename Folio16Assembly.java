package mars.mips.instructions.customlangs;

import mars.*;
import mars.mips.hardware.*;
import mars.mips.instructions.*;
import mars.simulator.Exceptions;
import mars.util.*;

/**
 * Folio16: a small 16-bit, library-themed register machine, as a MARS LE custom language.
 *
 * Install: put this file in mars/mips/instructions/customlangs/, build MARS LE, and pick
 * "Folio16" from the language list. Programs are ordinary MARS .asm files.
 *
 * How Folio16 maps onto MARS (see docs/DESIGN_NOTES.md for the reasons):
 *   bookmark registers B0..B7  =  MARS registers $t0..$t7 (register numbers 8..15)
 *   Zero flag                  =  MARS HI register (1 when the last result was 0)
 *   Negative flag              =  MARS LO register (1 when the last result was negative)
 *   program memory             =  the MARS text segment (one instruction per 32-bit word)
 *   data memory ("shelves")    =  256 words at the start of the MARS data segment
 *   every instruction word     =  0xFC00 in the top 16 bits, then the 16-bit Folio16 word
 *
 * 16-bit Folio16 word layouts (the low half of each 32-bit word):
 *   bind tear match merge diff   op(4) rd(3) rs(3) rt(3) 000
 *   append                       op(4) rd(3) rs(3) imm(6, signed)
 *   note                         op(4) rd(3) imm(9, signed)
 *   borrow shelve                op(4) r(3)  0      addr(8)
 *   turn blank overdue           op(4) addr(12)  (the instruction index)
 *   read write [text variant]    op(4) r(3)  mode(1) 00000000
 *   close                        1111 000000000000
 */
public class Folio16Assembly extends CustomAssembly {

    /** Top 16 bits of every Folio16 word. Opcode 111111 is unused by the MIPS instructions in MARS. */
    private static final String PREFIX = "111111 0000000000 ";

    private static final int ZERO_FLAG = 33;       // MARS HI register
    private static final int NEGATIVE_FLAG = 34;   // MARS LO register
    private static final int FIRST_BOOKMARK = 8;   // $t0
    private static final int LAST_BOOKMARK = 15;   // $t7
    private static final int DATA_WORDS = 256;

    @Override
    public String getName() {
        return "Folio16";
    }

    @Override
    public String getDescription() {
        return "A 16-bit library-themed register machine: bookmarks, shelves, and a book that runs until you CLOSE it";
    }

    // ------------------------------------------------------------------ helpers

    private static ProcessingException problem(ProgramStatement st, String message) {
        return new ProcessingException(st, message, Exceptions.SYSCALL_EXCEPTION);
    }

    /** Check that a register operand is a bookmark ($t0-$t7) and return its number. */
    private static int bookmark(ProgramStatement st, String op, int regNumber) throws ProcessingException {
        if (regNumber < FIRST_BOOKMARK || regNumber > LAST_BOOKMARK) {
            throw problem(st, op + ": register must be $t0-$t7 (B0-B7)");
        }
        return regNumber;
    }

    /** Value of a bookmark, as a signed 16-bit number. */
    private static int value(ProgramStatement st, String op, int regNumber) throws ProcessingException {
        return (int) (short) RegisterFile.getValue(bookmark(st, op, regNumber));
    }

    private static void store(int regNumber, int value) {
        RegisterFile.updateRegister(regNumber, (int) (short) value);
    }

    private static void setFlags(int result) {
        RegisterFile.updateRegister(ZERO_FLAG, result == 0 ? 1 : 0);
        RegisterFile.updateRegister(NEGATIVE_FLAG, result < 0 ? 1 : 0);
    }

    private static int shelfAddress(ProgramStatement st, String op, int index) throws ProcessingException {
        if (index < 0 || index >= DATA_WORDS) {
            throw problem(st, op + ": address " + index + " out of range (0 to " + (DATA_WORDS - 1) + ")");
        }
        return Memory.dataSegmentBaseAddress + 4 * index;
    }

    private static void jumpTo(int wordAddress) {
        RegisterFile.setProgramCounter((RegisterFile.getProgramCounter() & 0xF0000000) | (wordAddress << 2));
    }

    /** Text between the first and last double quote of a NumberFormatException message, or "". */
    private static String offendingText(NumberFormatException e) {
        String m = e.getMessage();
        if (m == null) return "";
        int a = m.indexOf('"');
        int b = m.lastIndexOf('"');
        return (a >= 0 && b > a) ? m.substring(a + 1, b) : "";
    }

    /** bind tear match merge diff: B[rd] = B[rs] op B[rt], then set Zero and Negative. */
    private abstract static class Alu implements SimulationCode {
        private final String name;

        Alu(String name) {
            this.name = name;
        }

        abstract int apply(int a, int b);

        public void simulate(ProgramStatement st) throws ProcessingException {
            int[] ops = st.getOperands();
            int rd = bookmark(st, name, ops[0]);
            int a = value(st, name, ops[1]);
            int b = value(st, name, ops[2]);
            int result = (int) (short) apply(a, b);   // wrap to signed 16 bits
            store(rd, result);
            setFlags(result);
        }
    }

    // ----------------------------------------------------------------- populate

    @Override
    protected void populate() {

        instructionList.add(
                new BasicInstruction("note $t1,-100",
                "Note : Load a constant (-256 to 255) into bookmark ($t1); flags unchanged",
                BasicInstructionFormat.I_FORMAT,
                PREFIX + "0001 fff sssssssss",
                new SimulationCode() {
                    public void simulate(ProgramStatement st) throws ProcessingException {
                        int[] ops = st.getOperands();
                        int rd = bookmark(st, "note", ops[0]);
                        if (ops[1] < -256 || ops[1] > 255) {
                            throw problem(st, "note: immediate " + ops[1] + " out of range (-256 to 255)");
                        }
                        store(rd, ops[1]);
                    }
                }));

        instructionList.add(
                new BasicInstruction("bind $t1,$t2,$t3",
                "Bind : Add - set ($t1) to ($t2) + ($t3); sets Zero and Negative",
                BasicInstructionFormat.R_FORMAT,
                PREFIX + "0010 fff sss ttt 000",
                new Alu("bind") {
                    int apply(int a, int b) {
                        return a + b;
                    }
                }));

        instructionList.add(
                new BasicInstruction("tear $t1,$t2,$t3",
                "Tear : Subtract - set ($t1) to ($t2) - ($t3); sets Zero and Negative",
                BasicInstructionFormat.R_FORMAT,
                PREFIX + "0011 fff sss ttt 000",
                new Alu("tear") {
                    int apply(int a, int b) {
                        return a - b;
                    }
                }));

        instructionList.add(
                new BasicInstruction("append $t1,$t2,-5",
                "Append : Set ($t1) to ($t2) plus a constant (-32 to 31); sets Zero and Negative",
                BasicInstructionFormat.I_FORMAT,
                PREFIX + "0100 fff sss tttttt",
                new SimulationCode() {
                    public void simulate(ProgramStatement st) throws ProcessingException {
                        int[] ops = st.getOperands();
                        int rd = bookmark(st, "append", ops[0]);
                        int a = value(st, "append", ops[1]);
                        if (ops[2] < -32 || ops[2] > 31) {
                            throw problem(st, "append: immediate " + ops[2] + " out of range (-32 to 31)");
                        }
                        int result = (int) (short) (a + ops[2]);
                        store(rd, result);
                        setFlags(result);
                    }
                }));

        instructionList.add(
                new BasicInstruction("match $t1,$t2,$t3",
                "Match : Bitwise AND - set ($t1) to ($t2) AND ($t3); sets Zero and Negative",
                BasicInstructionFormat.R_FORMAT,
                PREFIX + "0101 fff sss ttt 000",
                new Alu("match") {
                    int apply(int a, int b) {
                        return a & b;
                    }
                }));

        instructionList.add(
                new BasicInstruction("merge $t1,$t2,$t3",
                "Merge : Bitwise OR - set ($t1) to ($t2) OR ($t3); sets Zero and Negative",
                BasicInstructionFormat.R_FORMAT,
                PREFIX + "0110 fff sss ttt 000",
                new Alu("merge") {
                    int apply(int a, int b) {
                        return a | b;
                    }
                }));

        instructionList.add(
                new BasicInstruction("diff $t1,$t2,$t3",
                "Diff : Bitwise XOR - set ($t1) to ($t2) XOR ($t3); sets Zero and Negative",
                BasicInstructionFormat.R_FORMAT,
                PREFIX + "0111 fff sss ttt 000",
                new Alu("diff") {
                    int apply(int a, int b) {
                        return a ^ b;
                    }
                }));

        instructionList.add(
                new BasicInstruction("borrow $t1,100",
                "Borrow : Load shelf word 0-255 into bookmark ($t1); flags unchanged",
                BasicInstructionFormat.I_FORMAT,
                PREFIX + "1000 fff 0 ssssssss",
                new SimulationCode() {
                    public void simulate(ProgramStatement st) throws ProcessingException {
                        int[] ops = st.getOperands();
                        int rd = bookmark(st, "borrow", ops[0]);
                        int address = shelfAddress(st, "borrow", ops[1]);
                        try {
                            store(rd, Globals.memory.getWord(address));
                        } catch (AddressErrorException e) {
                            throw new ProcessingException(st, e);
                        }
                    }
                }));

        instructionList.add(
                new BasicInstruction("shelve $t1,100",
                "Shelve : Store bookmark ($t1) on shelf word 0-255; flags unchanged",
                BasicInstructionFormat.I_FORMAT,
                PREFIX + "1001 fff 0 ssssssss",
                new SimulationCode() {
                    public void simulate(ProgramStatement st) throws ProcessingException {
                        int[] ops = st.getOperands();
                        int v = value(st, "shelve", ops[0]);
                        int address = shelfAddress(st, "shelve", ops[1]);
                        try {
                            Globals.memory.setWord(address, v);
                        } catch (AddressErrorException e) {
                            throw new ProcessingException(st, e);
                        }
                    }
                }));

        instructionList.add(
                new BasicInstruction("turn label",
                "Turn : Jump to the instruction at label",
                BasicInstructionFormat.J_FORMAT,
                PREFIX + "1010 ffffffffffff",
                new SimulationCode() {
                    public void simulate(ProgramStatement st) throws ProcessingException {
                        jumpTo(st.getOperands()[0]);
                    }
                }));

        instructionList.add(
                new BasicInstruction("blank label",
                "Blank : Jump to label if the Zero flag is set",
                BasicInstructionFormat.J_FORMAT,
                PREFIX + "1011 ffffffffffff",
                new SimulationCode() {
                    public void simulate(ProgramStatement st) throws ProcessingException {
                        if (RegisterFile.getValue(ZERO_FLAG) != 0) {
                            jumpTo(st.getOperands()[0]);
                        }
                    }
                }));

        instructionList.add(
                new BasicInstruction("overdue label",
                "Overdue : Jump to label if the Negative flag is set",
                BasicInstructionFormat.J_FORMAT,
                PREFIX + "1100 ffffffffffff",
                new SimulationCode() {
                    public void simulate(ProgramStatement st) throws ProcessingException {
                        if (RegisterFile.getValue(NEGATIVE_FLAG) != 0) {
                            jumpTo(st.getOperands()[0]);
                        }
                    }
                }));

        instructionList.add(
                new BasicInstruction("read $t1",
                "Read : Read one integer line (-32768 to 32767) into bookmark ($t1); flags unchanged",
                BasicInstructionFormat.I_FORMAT,
                PREFIX + "1101 fff 0 00000000",
                new SimulationCode() {
                    public void simulate(ProgramStatement st) throws ProcessingException {
                        int rd = bookmark(st, "read", st.getOperands()[0]);
                        int v;
                        try {
                            v = SystemIO.readInteger(5);
                        } catch (NumberFormatException e) {
                            throw problem(st, "read: invalid input '" + offendingText(e) + "'");
                        } catch (NullPointerException e) {
                            throw problem(st, "read: end of input");
                        }
                        if (v < -32768 || v > 32767) {
                            throw problem(st, "read: invalid input '" + v + "' (range -32768 to 32767)");
                        }
                        store(rd, v);
                    }
                }));

        instructionList.add(
                new BasicInstruction("readtext $t1",
                "Read text : Read one character into bookmark ($t1); flags unchanged",
                BasicInstructionFormat.I_FORMAT,
                PREFIX + "1101 fff 1 00000000",
                new SimulationCode() {
                    public void simulate(ProgramStatement st) throws ProcessingException {
                        int rd = bookmark(st, "readtext", st.getOperands()[0]);
                        int c;
                        try {
                            c = SystemIO.readChar(12);
                        } catch (NullPointerException e) {
                            throw problem(st, "readtext: end of input");
                        } catch (IndexOutOfBoundsException e) {
                            throw problem(st, "readtext: invalid input '' (blank line)");
                        }
                        store(rd, c & 0xFF);
                    }
                }));

        instructionList.add(
                new BasicInstruction("write $t1",
                "Write : Print bookmark ($t1) as a signed decimal number and a newline",
                BasicInstructionFormat.I_FORMAT,
                PREFIX + "1110 fff 0 00000000",
                new SimulationCode() {
                    public void simulate(ProgramStatement st) throws ProcessingException {
                        int v = value(st, "write", st.getOperands()[0]);
                        SystemIO.printString(Integer.toString(v) + "\n");
                    }
                }));

        instructionList.add(
                new BasicInstruction("writetext $t1",
                "Write text : Print the low 8 bits of bookmark ($t1) as a character",
                BasicInstructionFormat.I_FORMAT,
                PREFIX + "1110 fff 1 00000000",
                new SimulationCode() {
                    public void simulate(ProgramStatement st) throws ProcessingException {
                        int v = value(st, "writetext", st.getOperands()[0]);
                        SystemIO.printString(String.valueOf((char) (v & 0xFF)));
                    }
                }));

        instructionList.add(
                new BasicInstruction("close",
                "Close : Halt the program",
                BasicInstructionFormat.R_FORMAT,
                PREFIX + "1111 000000000000",
                new SimulationCode() {
                    public void simulate(ProgramStatement st) throws ProcessingException {
                        throw new ProcessingException();   // normal termination, like the exit syscall
                    }
                }));
    }
}
