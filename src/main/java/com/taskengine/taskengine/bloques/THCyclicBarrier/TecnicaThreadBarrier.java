package com.taskengine.taskengine.bloques.THCyclicBarrier;

import com.taskengine.taskengine.bloques.Bloque;
import com.taskengine.taskengine.bloques.TecnicaBloques;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CyclicBarrier;

public class TecnicaThreadBarrier implements TecnicaBloques {
    private final List<Thread> hilos = new ArrayList<>();
    private final List<Bloque> bloques;

    public TecnicaThreadBarrier(List<Bloque> bloques, int numHilos, int prioridad) {
        this.bloques = bloques;

        CyclicBarrier barrera = new CyclicBarrier(numHilos);

        List<List<Bloque>> bloquesPorHilo = new ArrayList<>();
        for (int i = 0; i < numHilos; i++) {
            bloquesPorHilo.add(new ArrayList<>());
        }

        // Reparto por turnos: un bloque por hilo y se vuelve al primero.
        for (int i = 0; i < bloques.size(); i++) {
            bloquesPorHilo.get(i % numHilos).add(bloques.get(i));
        }

        // Todos los hilos esperan en la barrera el mismo número de rondas.
        int rondas = (bloques.size() + numHilos - 1) / numHilos;

        for (int i = 0; i < numHilos; i++) {
            TareaBloquesBarrier tarea =
                    new TareaBloquesBarrier(bloquesPorHilo.get(i), barrera, rondas);

            Thread hilo = new Thread(tarea, "hilo-" + (i + 1));
            hilo.setPriority(prioridad);
            hilos.add(hilo);
        }
    }

    @Override
    public int ejecutar() throws InterruptedException {
        for (Thread hilo : hilos) {
            hilo.start();
        }

        for (Thread hilo : hilos) {
            hilo.join();
        }

        int totalPrimos = 0;
        for (Bloque bloque : bloques) {
            totalPrimos += bloque.getPrimos();
        }

        return totalPrimos;
    }

    @Override
    public void detener() {
        for (Thread hilo : hilos) {
            hilo.interrupt();
        }
    }
}