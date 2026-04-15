Analysis:
Based on the samples below, I do not see a reason beyond 500 nodes for this particular task. Even 100 nodes seems suffice and going beyond would only minimally improve results. Funnily enough I have seen that with more nodes comes more mistaking an 8 for a 1. I guess it is because the empty holes in the 8s are not being read thoroughly enough, but the network is still correct majority of the time, so it is not a big issue. There is a noticable difference between 10 and 100 nodes that makes the network perform a decent amount better, but between 100 and 500 nodes it is not as noticable but still is generally more accurate (not in the sample provided though).
Sample 10 nodes:
-----------------------------------------------------------------------
Final training accuracy:   99.20%
Final validation accuracy: 91.11%
Final testing accuracy:    93.70%
Results matrix (rows = written number, columns = number guessed):
        0    1    2    3    4    5    6    7    8    9
 0:    23    0    0    0    1    0    1    0    0    0
 1:     0   26    0    0    0    0    0    0    0    0
 2:     0    0   25    0    0    0    0    0    0    0
 3:     0    0    0   24    0    1    0    0    0    0
 4:     0    0    0    0   31    0    0    0    1    0
 5:     0    0    0    0    0   22    0    0    0    1
 6:     0    1    0    0    0    0   24    0    0    0
 7:     0    0    0    0    0    0    0   28    0    1
 8:     0    4    1    0    0    0    0    0   31    0
 9:     0    1    0    2    0    1    0    1    0   19
-----------------------------------------------------------------------

Sample 100 nodes:
-----------------------------------------------------------------------
Final training accuracy:   99.52%
Final validation accuracy: 94.44%
Final testing accuracy:    95.93%
Results matrix (rows = written number, columns = number guessed):
        0    1    2    3    4    5    6    7    8    9
 0:    24    0    0    0    1    0    0    0    0    0
 1:     0   26    0    0    0    0    0    0    0    0
 2:     0    0   25    0    0    0    0    0    0    0
 3:     0    0    0   25    0    0    0    0    0    0
 4:     0    0    0    0   31    0    0    0    0    1
 5:     0    0    0    0    0   22    0    0    0    1
 6:     0    0    0    0    0    0   25    0    0    0
 7:     0    0    0    0    0    0    0   29    0    0
 8:     0    5    1    0    0    0    0    0   30    0
 9:     0    1    0    0    0    1    0    0    0   22
-----------------------------------------------------------------------

Sample 500 nodes:
-----------------------------------------------------------------------
Final training accuracy:   99.76%
Final validation accuracy: 93.33%
Final testing accuracy:    95.56%
Results matrix (rows = written number, columns = number guessed):
        0    1    2    3    4    5    6    7    8    9
 0:    24    0    0    0    1    0    0    0    0    0
 1:     0   25    0    0    0    0    1    0    0    0
 2:     0    0   25    0    0    0    0    0    0    0
 3:     0    0    0   25    0    0    0    0    0    0
 4:     0    0    0    0   31    0    0    0    0    1
 5:     0    0    0    0    0   22    0    0    0    1
 6:     0    0    0    0    0    0   25    0    0    0
 7:     0    0    0    0    0    0    0   29    0    0
 8:     0    5    1    0    0    0    0    0   30    0
 9:     0    1    0    0    0    1    0    0    0   22
-----------------------------------------------------------------------