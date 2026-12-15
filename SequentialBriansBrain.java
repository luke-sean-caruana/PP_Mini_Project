import java.awt.* ;
import javax.swing.* ;

public class SequentialBriansBrain {
    final static int N = 2048 ;
    final static int CELL_SIZE = 1 ;
    final static int DELAY = 100 ;

    static int [][] state = new int [N][N] ;
    static int [][] sums  = new int [N][N] ;

    static Display display = null ;

    static Boolean BENCHMARK = true ; //if true, don't display the board, just benchmark the calculation time
    static int ITERATIONS = 2500 ;

    public static void main(String[] args) {
        if (!BENCHMARK) {
            display = new Display() ;
        }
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
        else {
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
        int iter = 0 ;
        long startTime = 0;
        if (BENCHMARK) {
            startTime = System.nanoTime();
        }
        while(iter < ITERATIONS) {
            if (!BENCHMARK) {
                System.out.println("iter = " + iter++) ;
            }
            else{
                iter++ ;
            }

            for(int i = 0 ; i < N ; i++) {
                for(int j = 0 ; j < N ; j++) {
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

            // Update state of board values.
            for(int i = 0 ; i < N ; i++) {
                for(int j = 0 ; j < N ; j++) {
                    if (state [i] [j] == 100) { 
                        state [i] [j] = 1 ; // setting alive cells to dying cells
                    }
                    else if (state [i] [j] == 1) { 
                        state [i] [j] = 0 ; // setting dying cells to dead cells
                    }

                    else if (((sums [i] [j] >= 200) && (sums [i] [j] < 300)) && (state [i] [j] == 0)) {
                        state [i] [j] = 100 ; // setting dead cells to alive cells
                    } 
                }
            }
            if (!BENCHMARK) {
                display.repaint() ;
                pause() ;
            }
        }
        if (BENCHMARK) {
            long endTime = System.nanoTime();
            
        System.out.println("Calculation completed in " +
                ((endTime - startTime) / 1_000_000) + " milliseconds");
        }
    }

    static Integer randomState() {
        int[] states = {0, 1, 100};
        return states[(int) (Math.random() * 3)];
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
}
