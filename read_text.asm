# readtext reads a character; in command-line MARS each readtext takes one input line,
# so each character is on its own line
        readtext $t0
        write    $t0
        readtext $t1
        write    $t1
        writetext $t0
        writetext $t1
        note     $t2,10
        writetext $t2
        close
