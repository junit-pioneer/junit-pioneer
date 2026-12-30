/*
 * Copyright 2026 the original author or authors.
 *
 * All rights reserved. This program and the accompanying materials are
 * made available under the terms of the Eclipse Public License v2.0 which
 * accompanies this distribution and is available at
 *
 * http://www.eclipse.org/legal/epl-v20.html
 */

package org.junitpioneer.jupiter.random;

import static java.lang.String.format;

import org.junit.jupiter.api.extension.ExtensionConfigurationException;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junitpioneer.internal.PioneerAnnotationUtils;
import org.opentest4j.TestAbortedException;

/**
 * Determines the seeds for {@link Random @Random} parameters and reports the base seed if it was generated.
 */
class RandomSeedResolver {

	private static final ExtensionContext.Namespace NAMESPACE = ExtensionContext.Namespace
			.create(RandomSeedResolver.class);
	private static final String GENERATED_SEED_KEY = "generated seed";
	private static final String USED_GENERATED_SEED_KEY = "used generated seed";

	private RandomSeedResolver() {
		// private constructor to prevent instantiation of utility class
	}

	static long resolveSeed(Random annotation, ParameterContext parameterContext, ExtensionContext extensionContext) {
		if (annotation.seed() != 0L) {
			return annotation.seed();
		}
		return deriveSeed(resolveBaseSeed(extensionContext), parameterContext, extensionContext);
	}

	static long resolveBaseSeed(ExtensionContext context) {
		return PioneerAnnotationUtils
				.findClosestEnclosingAnnotation(context, Random.Seed.class)
				.map(Random.Seed::value)
				.or(() -> context
						.getConfigurationParameter(Random.SEED_CONFIGURATION_PARAMETER)
						.map(RandomSeedResolver::parseSeed))
				.orElseGet(() -> getGeneratedSeed(context));
	}

	private static long parseSeed(String seed) {
		try {
			return Long.parseLong(seed.trim());
		}
		catch (NumberFormatException e) {
			throw new ExtensionConfigurationException(
				format("Configuration parameter %s must be a whole number but was '%s'.",
					Random.SEED_CONFIGURATION_PARAMETER, seed),
				e);
		}
	}

	/**
	 * The seed is generated only once per test run, so that a single value is enough to reproduce all tests.
	 */
	private static long getGeneratedSeed(ExtensionContext context) {
		long seed = context
				.getRoot()
				.getStore(NAMESPACE)
				.computeIfAbsent(GENERATED_SEED_KEY, key -> new java.util.Random().nextLong(), Long.class); //NOSONAR should only be used for testing
		var store = context.getStore(NAMESPACE);
		store.put(USED_GENERATED_SEED_KEY, seed);
		// the key is unique to the context because stores also return the values of their parents
		store.computeIfAbsent(context.getUniqueId(), key -> {
			context.publishReportEntry(Random.SEED_CONFIGURATION_PARAMETER, String.valueOf(seed));
			return seed;
		});
		return seed;
	}

	/**
	 * Only uses information that is the same in each test run and doesn't depend on the execution order.
	 */
	private static long deriveSeed(long baseSeed, ParameterContext parameterContext, ExtensionContext context) {
		String uniqueId = context.getUniqueId();
		// if the tests are executed as part of a suite, the ID starts with the segments of the suite
		String testId = uniqueId.substring(Math.max(0, uniqueId.lastIndexOf("[engine:")));
		String parameterId = testId + parameterContext.getDeclaringExecutable() + parameterContext.getIndex();
		long hash = baseSeed;
		for (char c : parameterId.toCharArray()) {
			hash = 31 * hash + c;
		}
		return mix(hash);
	}

	/**
	 * The finalizer of the SplitMix64 algorithm. It is needed because similar seeds lead to similar random values.
	 */
	private static long mix(long value) {
		value = (value ^ (value >>> 30)) * 0xbf58476d1ce4e5b9L;
		value = (value ^ (value >>> 27)) * 0x94d049bb133111ebL;
		return value ^ (value >>> 31);
	}

	/**
	 * Adds the base seed to the exception if it was generated, so that the failure can be reproduced.
	 */
	static void addGeneratedSeed(ExtensionContext context, Throwable throwable) {
		Long seed = context.getStore(NAMESPACE).get(USED_GENERATED_SEED_KEY, Long.class);
		if (seed != null && !(throwable instanceof TestAbortedException)) {
			throwable.addSuppressed(new GeneratedSeedInfo(seed));
		}
	}

	/**
	 * Not an actual failure, but suppressed exceptions are printed together with the original one.
	 */
	private static class GeneratedSeedInfo extends RuntimeException {

		private static final long serialVersionUID = 1L;

		GeneratedSeedInfo(long seed) {
			super(format("Random values were generated with the seed %1$d. "
					+ "To reproduce them, annotate the test class with @Random.Seed(%1$dL) or set the configuration parameter %2$s=%1$d.",
				seed, Random.SEED_CONFIGURATION_PARAMETER), null, false, false);
		}

	}

}
