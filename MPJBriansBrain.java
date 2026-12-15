import mpi.* ;
import java.awt.* ;
import javax.swing.* ;

public class MPJBriansBrain {
    static int P, me, B ;
    final static int N = 2048 ;
    final static int CELL_SIZE = 1 ;
    final static int DELAY = 10 ;

    static int [][] state ;
    static int [][] sums ;

    static int [][] allStates ; // For display in process 0

    static Display display ;

    static Boolean BENCHMARK = true ; //if true, don't display the board, just benchmark the calculation time
    static int ITERATIONS = 2500 ;

    public static void main(String[] args) {
        MPI.Init(args) ;

        me = MPI.COMM_WORLD.Rank() ;
        P = MPI.COMM_WORLD.Size() ;
        B = N / P ;

        if (me == 0) {
            allStates = new int [N][N] ;
            if (!BENCHMARK) {
                display = new Display() ;
                ITERATIONS = Integer.MAX_VALUE ; // Run "indefinitely" if not benchmarking, substitute for while(true) as MPI.finalize() will never be called in that case.
            }
        }

        state = new int[B+2][N] ;
        sums  = new int[B+2][N] ;

        int begin = 1 ;
        int end = B + 1 ;

        // Define initial state of Life board
        if(!BENCHMARK) {
            for(int i = begin ; i < end ; i++) {
                for(int j = 0 ; j < N ; j++) {
                    state [i] [j] = randomState() ;
                }
            }
            if (me == 0) {
                display.repaint() ;
                pause() ;
            }
        }
        else { //Set fixed seed for benchmarking
            for(int i = begin ; i < end ; i++) {
                for(int j = 0 ; j < N ; j++) {
                    if(j%3 == 0 && j%5 == 0 && i%2 == 0) {
                        state [i] [j] = 100 ;
                    }
                    else if(i%4 == 1 && j%5 == 1 && i%6 == 1 && j%7 == 1) {
                        state [i] [j] = 1 ;
                    }
                    else {
                        state [i] [j] = 0 ;
                    }
                }
            }
        }

        if (!BENCHMARK) {
            displayStates() ;
        }

        long startTime = 0;
        MPI.COMM_WORLD.Barrier(); // Synchronize all processes before starting the timer
        if (me == 0 && BENCHMARK) {
            startTime = System.nanoTime();
        }

        int iter = 0 ;
        while(iter < ITERATIONS) {
            if (me == 0 && !BENCHMARK) {
                System.out.println("iter = " + iter++) ;
            } 
            else if(BENCHMARK) {
                iter++ ;
            }
            // Edge swap
            int next = (me + 1) % P ;
            int prev = (me - 1 + P) % P ;

            MPI.COMM_WORLD.Sendrecv(state [B], 0, N, MPI.INT, next, 0,
                                    state [0], 0, N, MPI.INT, prev, 0) ;
            MPI.COMM_WORLD.Sendrecv(state [1], 0, N, MPI.INT, prev, 0,
                                    state [B+1], 0, N, MPI.INT, next, 0) ;

            // Calculate neighbour sums.
            for(int i = begin ; i < end ; i++) {
                for(int j = 0 ; j < N ; j++) {
                    // find neighbours...
                    int ip = i + 1 ;
                    int im = i - 1 ;
                    int jp = (j + 1) % N ;
                    int jm = (j - 1 + N) % N ;

                    sums [i] [j] =
                        state [im] [jm] + state [im] [ j] + state [im] [jp] +
                        state [ i] [jm]                   + state [ i] [jp] +
                        state [ip] [jm] + state [ip] [ j] + state [ip] [jp] ;
                }
            }

            // Update state of board values.
            for(int i = begin ; i < end ; i++) {
                for(int j = 0 ; j < N ; j++) {
                    if (state [i] [j] == 100) {
                        state [i] [j] = 1 ;
                    }
                    else if (state [i] [j] == 1) {
                        state [i] [j] = 0 ;
                    }

                    else if (((sums [i] [j] >= 200) && (sums [i] [j] < 300)) && (state [i] [j] == 0)) {
                        state [i] [j] = 100 ;
                    } 
                }
            }
            
            if (!BENCHMARK) {
                displayStates() ;
            }
        }
        MPI.COMM_WORLD.Barrier(); // Synchronize all processes before stopping the timer
        if (me == 0 && BENCHMARK) {
            long endTime = System.nanoTime();

            System.out.println("Calculation completed in " +
                                ((endTime - startTime) / 1_000_000) + " milliseconds");
        }

        MPI.Finalize() ;
    }

    static Integer randomState() {
        int[] states = {0, 1, 100};
        return states[(int) (Math.random() * 3)];
    }

    static void pause() {
        try {
            Thread.sleep(DELAY) ;
        }
        catch(InterruptedException e) {
            e.printStackTrace() ;
            System.exit(1) ;
        }
    }

    public static void displayStates() {

        int[] localStates = new int[B * N];

        // Flatten the local grid
        for(int i = 1; i <= B; i++) {
            for(int j = 0; j < N; j++) {
                localStates[(i - 1) * N + j] = state[i][j];
            }
        }

        if(me == 0) {

            // Copy process 0's own rows
            for(int i = 0; i < B; i++) {
                for(int j = 0; j < N; j++) {
                    allStates[i][j] =
                        localStates[i * N + j];
                }
            }

            // Receive the remaining processes
            for(int src = 1; src < P; src++) {

                int[] received = new int[B * N];

                MPI.COMM_WORLD.Recv(
                    received, 0, B * N,
                    MPI.INT, src, 0
                );

                for(int i = 0; i < B; i++) {
                    for(int j = 0; j < N; j++) {
                        allStates[src * B + i][j] =
                            received[i * N + j];
                    }
                }
            }

            display.repaint();
            pause();

        } else {

            MPI.COMM_WORLD.Send(
                localStates, 0, B * N,
                MPI.INT, 0, 0
            );
        }
    }

    static class Display extends JPanel {

        final static int WINDOW_SIZE = N * CELL_SIZE ;

        Display() {

            setPreferredSize(new Dimension(WINDOW_SIZE, WINDOW_SIZE));

            JFrame frame = new JFrame("Brian's Brain");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setContentPane(this);
            frame.pack();
            frame.setVisible(true);
        }

        public void paintComponent(Graphics g) {
            g.setColor(Color.BLACK) ;
            g.fillRect(0, 0, WINDOW_SIZE, WINDOW_SIZE) ;
            for(int i = 0 ; i < N ; i++) {
                for(int j = 0 ; j < N ; j++) {
                    if(allStates [i] [j] == 100) {
                        g.setColor(Color.WHITE) ;
                        g.fillRect(CELL_SIZE * i, CELL_SIZE * j,
                                    CELL_SIZE, CELL_SIZE) ;
                    }
                    else if(allStates [i] [j] == 1) {
                        g.setColor(Color.BLUE) ;
                        g.fillRect(CELL_SIZE * i, CELL_SIZE * j,
                                    CELL_SIZE, CELL_SIZE) ;                        
                    }
                }
            } 
        }
    }
}
