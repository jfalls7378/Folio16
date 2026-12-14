# GCD by repeated subtraction (Euclid). Reads two positive numbers, prints their GCD.
# B0 ($t0) = a, B1 ($t1) = b, B2 ($t2) = scratch. tear sets Zero (a==b) and Negative (a<b).
        read    $t0
        read    $t1
top:    tear    $t2,$t0,$t1
        blank   done
        overdue smaller
        tear    $t0,$t0,$t1
        turn    top
smaller: tear   $t1,$t1,$t0
        turn    top
done:   write   $t0
        close
