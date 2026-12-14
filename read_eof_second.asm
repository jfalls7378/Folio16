# Shelf total: read two numbers, shelve them, borrow them back, add them.
        read    $t0
        shelve  $t0,0
        read    $t1
        shelve  $t1,1
        borrow  $t2,0
        borrow  $t3,1
        bind    $t4,$t2,$t3
        write   $t4
        close
