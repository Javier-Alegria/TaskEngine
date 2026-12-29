package com.taskengine.taskengine.bloques.ThreadRunnable;

import com.taskengine.taskengine.bloques.Bloque;
import com.taskengine.taskengine.bloques.TecnicaBloques;

import java.util.ArrayList;
import java.util.List;

// La que repartira y esperara
public class TecnicaThread implements TecnicaBloques {
    private final List<TareaBloques> tareas = new ArrayList<>();
    private final List<Thread> hilos = new ArrayList<>();


    public TecnicaThread(List<Bloque> bloques, int numHilos, int prioridad) {
        for (int i = 0; i < numHilos; i++) {
            TareaBloques tarea = new TareaBloques();
            Thread thread = new Thread(tarea, "hilo-" + (i + 1) );
            thread.setPriority(prioridad);

            tareas.add(tarea);
            hilos.add(thread);
        }

        /**
         * Es como repartir cartas a 4 jugadores: una a cada uno y, al llegar al ultimo al primero
         * El % hace esa vuelta, porque el resto de dividir entre 4 solo puede ser 0, 1, 2 o 3, como en la animacion que hice
         * Con eso me evito en IndexOutOfBoundException
         */
        for  (int i = 0; i < bloques.size(); i++) {
            tareas.get(i % numHilos).agregarBloque(bloques.get(i) );
        }
    }


    /**
     * Aqui es importante seperar el start del join pq sino los hilos se lanzaria de uno en uno
     * @return lel total de resultados de cada bloque
     * @throws InterruptedException
     */
    public int ejecutar() throws InterruptedException {
        int resultadosParciales = 0;

        for (Thread hilo : hilos){
            hilo.start();
        }

        for (Thread hilo : hilos){
            hilo.join();
        }

        for  (TareaBloques tarea : tareas){
            resultadosParciales += tarea.getResultadoParcial();
        }

        return resultadosParciales;
    }

    public void detener() {
        for (Thread hilo : hilos){
            hilo.interrupt();
        }
    }
}
