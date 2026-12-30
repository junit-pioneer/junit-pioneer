/*
 * Copyright 2024 the original author or authors.
 *
 * All rights reserved. This program and the accompanying materials are
 * made available under the terms of the Eclipse Public License v2.0 which
 * accompanies this distribution and is available at
 *
 * http://www.eclipse.org/legal/epl-v20.html
 */

package org.junitpioneer.jupiter.random;

import java.util.List;

public class RandomFloatParameterProvider extends RandomBoundedParameterProvider<Float> {

	public RandomFloatParameterProvider() {
		super(Long.MIN_VALUE, Long.MAX_VALUE);
	}

	@Override
	public List<Class<?>> getSupportedParameterTypes() {
		return List.of(Float.class, float.class);
	}

	@Override
	protected boolean isFractional() {
		return true;
	}

	@Override
	public Float provideRandomNumber(Long min, Long max) {
		float inclusiveMax = max;
		// the bound is exclusive, and rounding must not lead to larger values
		return Math.min(inclusiveMax, random.nextFloat(min, Math.nextUp(inclusiveMax)));
	}

}
