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
import static java.util.Comparator.comparing;
import static java.util.stream.Collectors.toList;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.ServiceLoader;
import java.util.Set;

import org.junit.jupiter.api.extension.ExtensionConfigurationException;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.InvocationInterceptor;
import org.junit.jupiter.api.extension.LifecycleMethodExecutionExceptionHandler;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolutionException;
import org.junit.jupiter.api.extension.ParameterResolver;
import org.junit.jupiter.api.extension.ReflectiveInvocationContext;
import org.junit.jupiter.api.extension.TestExecutionExceptionHandler;
import org.junitpioneer.internal.FieldFinder;

class RandomParameterExtension implements ParameterResolver, InvocationInterceptor, TestExecutionExceptionHandler,
		LifecycleMethodExecutionExceptionHandler {

	@Override
	public boolean supportsParameter(ParameterContext parameterContext, ExtensionContext extensionContext)
			throws ParameterResolutionException {
		return parameterContext.findAnnotation(org.junitpioneer.jupiter.random.Random.class).isPresent();
	}

	@Override
	public Object resolveParameter(ParameterContext parameterContext, ExtensionContext extensionContext)
			throws ParameterResolutionException {
		List<RandomParameterProvider> providers = ServiceLoader
				.load(RandomParameterProvider.class)
				.stream()
				.map(ServiceLoader.Provider::get)
				.collect(toList());
		var randomAnnotation = parameterContext.findAnnotation(org.junitpioneer.jupiter.random.Random.class);
		if (randomAnnotation.isEmpty()) {
			throw new ExtensionConfigurationException("No @Random found on parameter");
		}
		var random = new Random(
			RandomSeedResolver.resolveSeed(randomAnnotation.get(), parameterContext, extensionContext)); //NOSONAR should only be used for testing
		providers.forEach(provider -> provider.init(random, parameterContext, extensionContext));
		return instantiate(providers, parameterContext.getParameter(), null, Set.of());
	}

	/**
	 * The exception handlers are not called if the constructor of the test class fails.
	 */
	@Override
	public <T> T interceptTestClassConstructor(Invocation<T> invocation,
			ReflectiveInvocationContext<Constructor<T>> invocationContext, ExtensionContext extensionContext)
			throws Throwable {
		try {
			return invocation.proceed();
		}
		catch (Throwable throwable) { //NOSONAR the exception handlers also add the seed to all throwables
			RandomSeedResolver.addGeneratedSeed(extensionContext, throwable);
			throw throwable;
		}
	}

	@Override
	public void handleTestExecutionException(ExtensionContext context, Throwable throwable) throws Throwable {
		RandomSeedResolver.addGeneratedSeed(context, throwable);
		throw throwable;
	}

	@Override
	public void handleBeforeAllMethodExecutionException(ExtensionContext context, Throwable throwable)
			throws Throwable {
		RandomSeedResolver.addGeneratedSeed(context, throwable);
		throw throwable;
	}

	@Override
	public void handleBeforeEachMethodExecutionException(ExtensionContext context, Throwable throwable)
			throws Throwable {
		RandomSeedResolver.addGeneratedSeed(context, throwable);
		throw throwable;
	}

	@Override
	public void handleAfterEachMethodExecutionException(ExtensionContext context, Throwable throwable)
			throws Throwable {
		RandomSeedResolver.addGeneratedSeed(context, throwable);
		throw throwable;
	}

	@Override
	public void handleAfterAllMethodExecutionException(ExtensionContext context, Throwable throwable) throws Throwable {
		RandomSeedResolver.addGeneratedSeed(context, throwable);
		throw throwable;
	}

	// the providers are passed as an argument because extension instances can be shared between parallel tests
	private static Object instantiate(List<RandomParameterProvider> providers, Parameter parameter,
			Field correspondingField, Set<Class<?>> enclosingTypes) {
		try {
			if (isSupportedParameterType(providers, parameter.getType())) {
				return createRandomParameter(providers, parameter, correspondingField);
			}
			// only contains the types on the path to this parameter, so other fields can still have the same type
			var typesInCreation = new HashSet<>(enclosingTypes);
			typesInCreation.add(parameter.getType());
			var allArgsConstructor = findAllArgsConstructor(parameter.getType());
			var noArgsConstructor = findNoArgsConstructor(parameter.getType());
			if (allArgsConstructor.isPresent()) {
				// instantiate all fields
				var parameters = allArgsConstructor.get().getParameters();
				var args = new Object[parameters.length];
				for (int i = 0; i < parameters.length; i++) {
					if (isCircularReference(parameter.getType(), parameters[i].getType(), typesInCreation)) {
						args[i] = null;
					} else {
						// the field is only needed for its constraints, so the parameter doesn't have to match one
						Field field = FieldFinder.findMatchingField(parameter.getType(), parameters[i], i).orElse(null);
						args[i] = instantiate(providers, parameters[i], field, typesInCreation);
					}
				}
				return allArgsConstructor.get().newInstance(args);
			}
			if (noArgsConstructor.isPresent()) {
				var result = noArgsConstructor.get().newInstance();
				for (Field field : FieldFinder.findAllInstanceFields(parameter.getType())) {
					if (isCircularReference(parameter.getType(), field.getType(), typesInCreation)) {
						// leave it as null, otherwise this would never end
						continue;
					}
					var setter = findSetterMethod(field, parameter.getType());
					if (setter.isEmpty()) {
						if (field.getDeclaringClass() != parameter.getType()) {
							// inherited fields can be internal to the superclass
							continue;
						}
						throw new ParameterResolutionException(
							format("Could not instantiate %s because setter was not found for %s",
								parameter.getType().getSimpleName(), field.getName()));
					}
					var setterParam = setter.get().getParameters()[0];
					var arg = instantiate(providers, setterParam, field, typesInCreation);
					setter.get().invoke(result, arg);
				}
				return result;
			}
			throw new ExtensionConfigurationException(format(
				"No suitable constructor was found for instantiating %s through @Random (could be a missing random parameter provider).",
				parameter.getType().getSimpleName()));
		}
		catch (InstantiationException | IllegalAccessException | InvocationTargetException e) {
			throw new ParameterResolutionException("Unexpected error while creating random parameter.", e);
		}
	}

	private static boolean isCircularReference(Class<?> clazzType, Class<?> fieldType, Set<Class<?>> typesInCreation) {
		return clazzType.isAssignableFrom(fieldType) || typesInCreation.contains(fieldType);
	}

	private static Optional<Method> findSetterMethod(Field field, Class<?> type) {
		String name = normalize(field.getName());
		Class<?> fieldType = field.getType();
		try {
			return Optional.of(type.getMethod("set" + name, fieldType));
		}
		catch (NoSuchMethodException e) {
			return Optional.empty();
		}
	}

	private static String normalize(String name) {
		return name.substring(0, 1).toUpperCase() + name.substring(1);
	}

	private static boolean isSupportedParameterType(List<RandomParameterProvider> providers, Class<?> type) {
		return providers.stream().anyMatch(provider -> supportsParameterType(provider, type));
	}

	private static Object createRandomParameter(List<RandomParameterProvider> providers, Parameter parameter,
			Field correspondingField) {
		return providers
				.stream()
				.filter(provider -> supportsParameterType(provider, parameter.getType()))
				.map(provider -> provider.provideRandomParameter(parameter, correspondingField))
				.findFirst()
				.orElseThrow(() -> new ParameterResolutionException(
					format("Unable to instantiate random parameter %s, there was a problem with the providers.",
						parameter.getType())));
	}

	/**
	 * Enums are a special use-case: all enums can be injected via reflection so we don't need to check for inheritance.
	 */
	private static boolean supportsParameterType(RandomParameterProvider provider, Class<?> type) {
		return provider
				.getSupportedParameterTypes()
				.stream()
				.anyMatch(supported -> type.isAssignableFrom(supported)
						|| (supported.isAssignableFrom(type) && type.isEnum()));
	}

	/**
	 * Uses the constructor with the fewest parameters because the order of the constructors is not specified.
	 * Copy constructors are the last resort because they would be called with {@code null}.
	 */
	private static Optional<Constructor<?>> findAllArgsConstructor(Class<?> type) {
		return Arrays
				.stream(type.getConstructors())
				.filter(RandomParameterExtension::isAllArgsConstructor)
				.min(comparing(RandomParameterExtension::isCopyConstructor)
						.thenComparing(Constructor::getParameterCount))
				// without parameters, there might still be setters for inherited fields
				.filter(constructor -> constructor.getParameterCount() > 0)
				.filter(constructor -> !isCopyConstructor(constructor) || findNoArgsConstructor(type).isEmpty());
	}

	private static boolean isCopyConstructor(Constructor<?> constructor) {
		return constructor.getParameterCount() == 1
				&& constructor.getParameterTypes()[0] == constructor.getDeclaringClass();
	}

	private static boolean isAllArgsConstructor(Constructor<?> constructor) {
		return constructor
				.getParameterCount() >= FieldFinder.findInstanceFields(constructor.getDeclaringClass()).size();
	}

	private static Optional<Constructor<?>> findNoArgsConstructor(Class<?> type) {
		try {
			return Optional.of(type.getConstructor());
		}
		catch (NoSuchMethodException e) {
			return Optional.empty();
		}
	}

}
