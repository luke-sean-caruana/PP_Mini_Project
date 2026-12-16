import java.awt.* ;
import javax.swing.* ;

import java.util.concurrent.BrokenBarrierException;
import java.util.concurrent.CyclicBarrier;

public class ThreadedSquaresBriansBrain extends Thread {

    final static int P = 4 ; // Perfect square whose sqrt divides N (e.g. 4 or 16 for N = 2048)
    final static int N = 2048 ;
    final static int CELL_SIZE = 1 ;
    final static int DELAY = 10 ;

    // Shared by all P workers
    final static CyclicBarrier barrier = new CyclicBarrier(P);

    static int [][] state = new int [N][N] ;
    static int [][] sums  = new int [N][N] ;

    static Display display = null ;
    static long startTime = 0;

    static Boolean BENCHMARK = true ; //if true, don't display the board, just benchmark the calculation time
    static int ITERATIONS = 2500 ;

    public static void main(String args []) throws Exception {
        // Define initial state of board
        if(!BENCHMARK) {
            for(int i = 0 ; i < N ; i++) {
                for(int j = 0 ; j < N ; j++) {
                    state [i] [j] = randomState() ;
                }
            }
            display = new Display() ;
            display.repaint() ;
            pause() ;
        }
        else { //Fixed seed for benchmarking
            for(int i = 0 ; i < N ; i++) {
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

        ThreadedSquaresBriansBrain [] threads = new ThreadedSquaresBriansBrain[P] ;
        for(int me = 0 ; me < P ; me++) {
            threads [me] = new ThreadedSquaresBriansBrain(me) ;
            threads [me].start() ;
        }

        for(int me = 0 ; me < P ; me++) {
            threads [me].join() ;
        }
    }

    static class Display extends JPanel {

        final static int WINDOW_SIZE = N * CELL_SIZE ;

        Display() {

            setPreferredSize(new Dimension(WINDOW_SIZE, WINDOW_SIZE));

            JFrame frame = new JFrame("Brian's Brain (Squares)");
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
                    if(state [i] [j] == 100) {
                        g.setColor(Color.WHITE) ;
                        g.fillRect(CELL_SIZE * i, CELL_SIZE * j,
                                    CELL_SIZE, CELL_SIZE) ;
                    }
                    else if(state [i] [j] == 1) {
                        g.setColor(Color.BLUE) ;
                        g.fillRect(CELL_SIZE * i, CELL_SIZE * j,
                                    CELL_SIZE, CELL_SIZE) ;
                    }
                }
            }
        }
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

    static void synch() {
        try {
                barrier.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            } catch (BrokenBarrierException e) {
                return;
            }
    }

    static Integer randomState() {
        int[] states = {0, 1, 100};
        return states[(int) (Math.random() * 3)];
    }

    int me ;

    public ThreadedSquaresBriansBrain(int me) {
        this.me = me ;
    }

    int iter = 0 ;
    public void run() {
        int gridSize = (int) Math.sqrt(P);
        int blockSize = N / gridSize;

        int row = me / gridSize;
        int col = me % gridSize;

        int iBegin = row * blockSize;
        int iEnd = iBegin + blockSize;

        int jBegin = col * blockSize;
        int jEnd = jBegin + blockSize;

        synch() ;
        if (BENCHMARK && me == 0) {
            startTime = System.nanoTime();
        }
        while(iter < ITERATIONS) {
            if (me == 0 && !BENCHMARK) {
                System.out.println("iter = " + iter) ;
            }
            iter++ ;

            // Calculate neighbour sums.
            for(int i = iBegin ; i < iEnd ; i++) {
                for(int j = jBegin ; j < jEnd ; j++) {
                    // find neighbours...
                    int ip = (i + 1) % N ;
                    int im = (i - 1 + N) % N ;
                    int jp = (j + 1) % N ;
                    int jm = (j - 1 + N) % N ;

                    sums [i] [j] =
                        state [im] [jm] + state [im] [ j] + state [im] [jp] +
                        state [ i] [jm]                   + state [ i] [jp] +
                        state [ip] [jm] + state [ip] [ j] + state [ip] [jp] ;
                }
            }
            synch();

            // Update state of board values.
            for(int i = iBegin ; i < iEnd ; i++) {
                for(int j = jBegin ; j < jEnd ; j++) {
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
            synch();

            if (me == 0 && !BENCHMARK) {
                display.repaint() ;
                pause() ;
            }
        }
        synch();
        if (BENCHMARK && me == 0) {
            long endTime = System.nanoTime();

            System.out.println("Calculation completed in " +
                                ((endTime - startTime) / 1_000_000) + " milliseconds");
        }
    }
}
