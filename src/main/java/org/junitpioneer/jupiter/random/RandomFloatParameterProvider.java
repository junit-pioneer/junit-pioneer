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

import static java.lang.String.format;

import java.util.List;

import org.junit.jupiter.api.extension.ParameterResolutionException;
import org.junitpioneer.internal.PioneerRandomUtils;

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
		// large limits might have to be rounded, which must not extend the range
		float inclusiveMin = min;
		if (PioneerRandomUtils.compare(inclusiveMin, min) < 0) {
			inclusiveMin = Math.nextUp(inclusiveMin);
		}
		float inclusiveMax = max;
		if (PioneerRandomUtils.compare(inclusiveMax, max) > 0) {
			inclusiveMax = Math.nextDown(inclusiveMax);
		}
		if (inclusiveMax < inclusiveMin) {
			throw new ParameterResolutionException(
				format("There is no float that is at least %d and at most %d.", min, max));
		}
		// the bound is exclusive, and rounding must not lead to larger values
		return Math.min(inclusiveMax, random.nextFloat(inclusiveMin, Math.nextUp(inclusiveMax)));
	}

}
