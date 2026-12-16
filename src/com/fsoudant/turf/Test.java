package com.fsoudant.turf;

public class Test {
	public static void main(final String... args) {
		System.out.print("\033[22;1H");
		System.out.print("\033[J"); // clear screen from cursor down
		System.out.print("\033[24;1HPress enter key");
	}

	public Test() {
		// TODO Auto-generated constructor stub
	}
}
