# Fibonacci until 16-bit signed overflow. Prints each term; when bind wraps negative
# (Negative flag set) it prints the wrapped value and stops.
        note    $t0,0
        note    $t1,1
loop:   write   $t0
        bind    $t2,$t0,$t1
        overdue wrapped
        append  $t0,$t1,0
        append  $t1,$t2,0
        turn    loop
wrapped: write  $t2
        close
