package com.fsoudant.turf.lightgbm;

public class MatrixData {
	public final int[] group;
	public final float[] labels;
	public final float[] matrix;
	public final int nRows;
	public final float[] weights;

	public MatrixData(final float[] matrix, final float[] labels, final float[] weights, final int[] group, final int nRows) {
		this.matrix = matrix;
		this.labels = labels;
		this.weights = weights;
		this.group = group;
		this.nRows = nRows;
	}
}
