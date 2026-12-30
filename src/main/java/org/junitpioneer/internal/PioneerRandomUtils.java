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

import java.util.random.RandomGenerator;

/**
 * Utility class for generating random values.
 */
public class PioneerRandomUtils {

	private PioneerRandomUtils() {
		// private constructor to prevent instantiation of utility class
	}

	public static String randomAlphanumericCharacter(RandomGenerator rng) {
		var alphanumerics = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
		return String.valueOf(alphanumerics.charAt(rng.nextInt(0, alphanumerics.length())));
	}

}
