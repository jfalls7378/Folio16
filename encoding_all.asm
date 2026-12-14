# One of each instruction (read/write in the number variants and writetext).
# Checked against encoding_all.hex. B1..B7 are $t1..$t7.
        note    $t1,-2
        bind    $t2,$t1,$t1
        tear    $t3,$t2,$t1
        append  $t4,$t3,-1
        match   $t5,$t4,$t3
        merge   $t6,$t5,$t4
        diff    $t7,$t6,$t5
        shelve  $t1,255
        borrow  $t2,7
        blank   end
        overdue end
        turn    end
        read    $t0
        writetext $t3
end:    close
