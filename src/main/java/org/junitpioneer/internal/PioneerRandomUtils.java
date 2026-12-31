/*
 * Copyright 2025 the original author or authors.
 *
 * All rights reserved. This program and the accompanying materials are
 * made available under the terms of the Eclipse Public License v2.0 which
 * accompanies this distribution and is available at
 *
 * http://www.eclipse.org/legal/epl-v20.html
 */

package org.junitpioneer.internal;

import java.math.BigDecimal;
import java.util.random.RandomGenerator;

/**
 * Utility class for generating random values.
 */
public class PioneerRandomUtils {

	private PioneerRandomUtils() {
		// private constructor to prevent instantiation of utility class
	}

	/**
	 * Like {@link RandomGenerator#nextLong(long, long)} but {@code max} is inclusive.
	 */
	public static long nextLongInclusive(RandomGenerator rng, long min, long max) {
		if (max < Long.MAX_VALUE) {
			return rng.nextLong(min, max + 1);
		}
		// max + 1 would overflow, so the range is shifted instead
		return min > Long.MIN_VALUE ? rng.nextLong(min - 1, max) + 1 : rng.nextLong();
	}

	/**
	 * Compares the exact values, unlike the comparison operators, which round the {@code long} first.
	 */
	public static int compare(double floatingPoint, long number) {
		return new BigDecimal(floatingPoint).compareTo(BigDecimal.valueOf(number)); //NOSONAR BigDecimal.valueOf(double) is not exact
	}

	public static String randomAlphanumericCharacter(RandomGenerator rng) {
		var alphanumerics = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
		return String.valueOf(alphanumerics.charAt(rng.nextInt(0, alphanumerics.length())));
	}

}
