# Sum 1..10 with a counting loop
        note   $t0,10
        note   $t1,0
        note   $t2,1
loop:   bind   $t1,$t1,$t0
        tear   $t0,$t0,$t2
        blank  show
        turn   loop
show:   write  $t1
        close
