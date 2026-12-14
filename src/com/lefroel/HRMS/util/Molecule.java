package com.lefroel.HRMS.util;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Molecule {
    private static final double C12 = 12.0;
    private static final double H1 = 1.0078;
    private static final double N14 = 14.0031;
    private static final double O16 = 15.9949;
    private static final double O16Error = 15.9949*0.000005;
    private static final double N14Error = 14.0031*0.000005;
    private static final double C12Error = 12.0*0.000005;
    private static final double H1Error = 1.0078*0.000005;
    private double molmass;
    private List<List<Double>> decompositions = new ArrayList<>();

    public Molecule (double molecular_mass) {
        molmass = molecular_mass;
    }

    public static String getDecomposedFormula(List<Double> decomposition) {
        String out = "";
        int cfrequency = 0;
        int hfrequency = 0;
        int ofrequency = 0;
        int nfrequency = 0;
        for (Double atom : decomposition) {
            if (C12 - C12Error < atom && atom < C12 + C12Error) {
                cfrequency++;
                continue;
            }
            if (N14 - N14Error < atom && atom < N14 + N14Error) {
                nfrequency++;
                continue;
            }
            if (O16 - O16Error < atom && atom < O16 + O16Error) {
                ofrequency++;
                continue;
            }
            if (H1 - H1Error < atom && atom < H1 + H1Error) {
                hfrequency++;
                continue;
            }
        }
        out += "C" + cfrequency +
                (hfrequency != 0 ? "H" + hfrequency : "") +
                (nfrequency != 0 ? "N" + nfrequency : "") +
                (ofrequency != 0 ? "O" + ofrequency : "");
        return out;
    }

    double[] alphabet = {12.0, 1.0078, 15.9949, 14.0031}; // Molecular weights of 'c', 'h', 'o', 'n'

    public List<List<Double>> findDecompositions() {
        decompositions.clear();
        decompose(molmass, 0, new ArrayList<>());
        return decompositions;
    }

    private void decompose(double remainingMass, int startIndex, List<Double> currentDecomposition) {
        if (remainingMass < molmass*0.000005) {
            decompositions.add(new ArrayList<>(currentDecomposition));
            return;
        } else if (remainingMass < H1 - H1Error) {
            System.out.println(getDecomposedFormula(currentDecomposition) + ": " + remainingMass);
            return; // if there is less than 1 proton left, it's a dead end
        } /*else if (remainingMass - C12 > 0) {
            currentDecomposition.add(C12);
            decompose(remainingMass - C12, startIndex, currentDecomposition);
            currentDecomposition.remove(currentDecomposition.size() - 1);
        }*/
        for (int i = startIndex; i < alphabet.length; i++) {
            double component = alphabet[i];
            if (remainingMass - component >= 0) {
                if ((component == H1) && (Collections.frequency(currentDecomposition, C12)*2+2 <=
                        Collections.frequency(currentDecomposition, H1))) return; // if we want to add too many protons
                currentDecomposition.add(component);
                decompose(remainingMass - component, i, currentDecomposition);
                currentDecomposition.remove(currentDecomposition.size() - 1);
            }
        }
    }



}
