package com.taskengine.taskengine.bloques;

import com.taskengine.taskengine.bloques.ThreadRunnable.TecnicaThread;

import java.util.List;

public class MainPrueba {
    static void main() throws InterruptedException {
        List<Bloque> bloques = Bloque.dividir(20000, 10);
        TecnicaThread tecnica = new TecnicaThread(bloques, 4, 5);

        // main hace de hilo coordinador: se queda aqui hasta que terminan todos los hilos
        int total = tecnica.ejecutar();

        for (Bloque b : bloques) {
            System.out.println("B" + b.getNumero() + " [" + b.getInicio() + "-" + b.getFin() + "] "
                    + b.getPrimos() + " " + b.getEstado() + " " + b.getNombreHilo());
        }
        System.out.println("Total: " + total);
    }
}
