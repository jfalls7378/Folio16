# append with 0 copies a register; append can also work in place
        note   $t0,123
        append $t1,$t0,0
        write  $t1
        append $t2,$t1,-23
        write  $t2
        append $t0,$t0,1
        write  $t0
        close
