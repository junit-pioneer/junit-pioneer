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

import static org.junitpioneer.testkit.assertion.PioneerAssert.assertThat;

import java.math.BigDecimal;
import java.math.BigInteger;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtensionConfigurationException;
import org.junit.jupiter.api.extension.ParameterResolutionException;
import org.junitpioneer.testkit.ExecutionResults;
import org.junitpioneer.testkit.PioneerTestKit;

import jakarta.validation.constraints.AssertFalse;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Negative;
import jakarta.validation.constraints.NegativeOrZero;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@DisplayName("Random parameter extension")
public class RandomParameterExtensionTests {

	@Test
	@DisplayName("should work with all the types included in SupportedTypes class")
	void shouldWorkWithAllSupportedTypes() {
		ExecutionResults results = PioneerTestKit
				.executeTestMethodWithParameterTypes(RandomParameterTestCases.class, "allSupportedTypes",
					SupportedTypes.class);

		assertThat(results).hasSingleSucceededTest();
	}

	@Test
	@DisplayName("should work with javax/jakarta validation annotations on primitive parameter types")
	void shouldWorkWithValidationOnParameter() {
		ExecutionResults results = PioneerTestKit
				.executeTestMethodWithParameterTypes(RandomParameterTestCases.class, "primitive", int.class);

		assertThat(results).hasSingleSucceededTest();
	}

	@Test
	@DisplayName("should work with javax/jakarta validation annotations on String parameter types")
	void shouldWorkWithValidationOnStringParameter() {
		ExecutionResults results = PioneerTestKit
				.executeTestMethodWithParameterTypes(RandomParameterTestCases.class, "randomString", String.class);

		assertThat(results).hasSingleSucceededTest();
	}

	@Test
	@DisplayName("should work with javax/jakarta validation annotations on fields in the parameter type")
	void shouldWorkWithSimpleTypesWithJakartaValidationOnFields() {
		ExecutionResults results = PioneerTestKit
				.executeTestMethodWithParameterTypes(RandomParameterTestCases.class, "simpleType", Simple.class);

		assertThat(results).hasSingleSucceededTest();
	}

	@Test
	@DisplayName("should work with javax/jakarta validation annotations on nested types in the parameter type")
	void shouldHaveValidFields() {
		ExecutionResults results = PioneerTestKit
				.executeTestMethodWithParameterTypes(RandomParameterTestCases.class, "complexType", Complex.class);

		assertThat(results).hasSingleSucceededTest();
	}

	@Test
	@DisplayName("should find fields by name")
	void shouldFindFieldsByName() {
		ExecutionResults results = PioneerTestKit
				.executeTestMethodWithParameterTypes(RandomParameterTestCases.class, "fieldsByName", ByName.class);

		assertThat(results).hasSingleSucceededTest();
	}

	@Test
	@DisplayName("should find fields by index")
	void shouldFindFieldsByIndex() {
		ExecutionResults results = PioneerTestKit
				.executeTestMethodWithParameterTypes(RandomParameterTestCases.class, "fieldsByIndex", ByIndex.class);

		assertThat(results).hasSingleSucceededTest();
	}

	@Test
	@DisplayName("should be able to set fields with setters")
	void shouldWorkWithSetters() {
		ExecutionResults results = PioneerTestKit
				.executeTestMethodWithParameterTypes(RandomParameterTestCases.class, "withSetters", WithSetters.class);

		assertThat(results).hasSingleSucceededTest();
	}

	@Test
	@DisplayName("should not allow contradicting constraint annotations")
	void doesNotAllowContradictingConstraints() {
		ExecutionResults results = PioneerTestKit
				.executeTestMethodWithParameterTypes(RandomParameterTestCases.class, "cantBeBoth", boolean.class);

		assertThat(results)
				.hasSingleFailedTest()
				.withExceptionInstanceOf(ParameterResolutionException.class)
				.hasCauseInstanceOf(ExtensionConfigurationException.class)
				.hasMessageContaining("At most one of these can be present");
	}

	@Test
	@DisplayName("should not fail when a field has the same type as the parameter we try to inject")
	void doesNotFailForSelfReference() {
		ExecutionResults results = PioneerTestKit
				.executeTestMethodWithParameterTypes(RandomParameterTestCases.class, "selfReference", SelfRef.class);

		assertThat(results).hasSingleSucceededTest();
	}

	@Test
	@DisplayName("should inject an enum type parameter or field correctly")
	void injectsEnum() {
		ExecutionResults results = PioneerTestKit
				.executeTestMethodWithParameterTypes(RandomParameterTestCases.class, "enumInjection", Gender.class);

		assertThat(results).hasSingleSucceededTest();
	}

	@Test
	@DisplayName("should inject a concrete implementation (any) into an abstract parameter")
	void worksWithInheritance() {
		ExecutionResults results = PioneerTestKit
				.executeTestMethodWithParameterTypes(RandomParameterTestCases.class, "inheritanceTest", Number.class);

		assertThat(results).hasSingleSucceededTest();
	}

	@Test
	@DisplayName("should validate ranges for min/max constraints")
	void shouldValidateRangesForMinAndMaxConstraints() {
		ExecutionResults results = PioneerTestKit
				.executeTestMethodWithParameterTypes(RandomParameterTestCases.class, "cantBeInRange", int.class);

		assertThat(results)
				.hasSingleFailedTest()
				.withExceptionInstanceOf(ParameterResolutionException.class)
				.hasMessageContaining("Invalid range between @Max and @Min");
	}

	@Test
	@DisplayName("should ignore static fields when finding fields by index")
	void ignoresStaticFieldsByIndex() {
		ExecutionResults results = PioneerTestKit
				.executeTestMethodWithParameterTypes(RandomParameterTestCases.class, "staticFieldByIndex",
					StaticFieldByIndex.class);

		assertThat(results).hasSingleSucceededTest();
	}

	@Test
	@DisplayName("should ignore static fields when finding fields by type")
	void ignoresStaticFieldsByType() {
		ExecutionResults results = PioneerTestKit
				.executeTestMethodWithParameterTypes(RandomParameterTestCases.class, "staticFieldByType",
					StaticFieldByType.class);

		assertThat(results).hasSingleSucceededTest();
	}

	@Test
	@DisplayName("should validate ranges after applying sign constraints")
	void shouldValidateRangesForSignConstraints() {
		ExecutionResults results = PioneerTestKit
				.executeTestMethodWithParameterTypes(RandomParameterTestCases.class, "cantBeNegative", int.class);

		assertThat(results)
				.hasSingleFailedTest()
				.withExceptionInstanceOf(ParameterResolutionException.class)
				.hasMessageContaining("Invalid range");
	}

	@Test
	@DisplayName("should include zero for @NegativeOrZero")
	void negativeOrZeroIncludesZero() {
		ExecutionResults results = PioneerTestKit
				.executeTestMethodWithParameterTypes(RandomParameterTestCases.class, "onlyZero", int.class);

		assertThat(results).hasSingleSucceededTest();
	}

	@Test
	@DisplayName("should not generate positive floating-point numbers for @NegativeOrZero")
	void negativeOrZeroFloatingPoint() {
		ExecutionResults results = PioneerTestKit
				.executeTestMethodWithParameterTypes(RandomParameterTestCases.class, "negativeOrZero", double.class,
					float.class);

		assertThat(results).hasNumberOfSucceededTests(50).hasNumberOfFailedTests(0);
	}

	@Test
	@DisplayName("should generate lower case letters for unconstrained characters")
	void generatesLowerCaseLetters() {
		ExecutionResults results = PioneerTestKit
				.executeTestMethodWithParameterTypes(RandomParameterTestCases.class, "lowerCaseLetter", char.class);

		assertThat(results).hasNumberOfSucceededTests(50).hasNumberOfFailedTests(0);
	}

	@Test
	@DisplayName("should limit the length of strings if only the minimum size is set")
	void limitsLengthWithoutMaximumSize() {
		ExecutionResults results = PioneerTestKit
				.executeTestMethodWithParameterTypes(RandomParameterTestCases.class, "onlyMinimumSize", String.class);

		assertThat(results).hasSingleSucceededTest();
	}

	@Test
	@DisplayName("should be able to generate the maximum value of whole number types")
	void generatesMaximumValues() {
		ExecutionResults results = PioneerTestKit
				.executeTestMethodWithParameterTypes(RandomParameterTestCases.class, "maximumValues", byte.class,
					short.class, int.class, long.class, BigDecimal.class);

		assertThat(results).hasSingleSucceededTest();
	}

	@Test
	@DisplayName("should treat @Min and @Max as inclusive")
	void minAndMaxAreInclusive() {
		ExecutionResults results = PioneerTestKit
				.executeTestMethodWithParameterTypes(RandomParameterTestCases.class, "singleValue", int.class,
					long.class, char.class, double.class, float.class, double.class);

		assertThat(results).hasSingleSucceededTest();
	}

	@Test
	@DisplayName("should generate fractions between zero and one for sign constraints")
	void signConstraintsAllowFractions() {
		ExecutionResults results = PioneerTestKit
				.executeTestMethodWithParameterTypes(RandomParameterTestCases.class, "fractions", double.class,
					float.class, double.class, float.class);

		assertThat(results).hasNumberOfSucceededTests(50).hasNumberOfFailedTests(0);
	}

	@Test
	@DisplayName("should not accept zero as the only value for @Positive floating-point numbers")
	void positiveFloatingPointExcludesZero() {
		ExecutionResults results = PioneerTestKit
				.executeTestMethodWithParameterTypes(RandomParameterTestCases.class, "cantBePositive", double.class);

		assertThat(results)
				.hasSingleFailedTest()
				.withExceptionInstanceOf(ParameterResolutionException.class)
				.hasMessageContaining("Invalid range");
	}

	@Test
	@DisplayName("should not require setters for static fields")
	void ignoresStaticFieldsWithSetters() {
		ExecutionResults results = PioneerTestKit
				.executeTestMethodWithParameterTypes(RandomParameterTestCases.class, "staticFieldWithSetters",
					StaticFieldWithSetters.class);

		assertThat(results).hasSingleSucceededTest();
	}

	@Test
	@DisplayName("should not set fields with the same type as the parameter when using setters")
	void doesNotFailForSelfReferenceWithSetters() {
		ExecutionResults results = PioneerTestKit
				.executeTestMethodWithParameterTypes(RandomParameterTestCases.class, "selfReferenceWithSetters",
					SelfRefWithSetters.class);

		assertThat(results).hasSingleSucceededTest();
	}

	@Test
	@DisplayName("should support BigInteger")
	void supportsBigInteger() {
		ExecutionResults results = PioneerTestKit
				.executeTestMethodWithParameterTypes(RandomParameterTestCases.class, "bigInteger", BigInteger.class,
					BigInteger.class);

		assertThat(results).hasSingleSucceededTest();
	}

	@Test
	@DisplayName("should use the strictest limit if @Min or @Max are repeated")
	void usesStrictestLimits() {
		ExecutionResults results = PioneerTestKit
				.executeTestMethodWithParameterTypes(RandomParameterTestCases.class, "repeatedLimits", int.class);

		assertThat(results).hasSingleSucceededTest();
	}

	@Test
	@DisplayName("should generate characters outside of the default range if constrained")
	void generatesOtherCharacters() {
		ExecutionResults results = PioneerTestKit
				.executeTestMethodWithParameterTypes(RandomParameterTestCases.class, "otherCharacters", char.class,
					char.class, char.class);

		assertThat(results).hasNumberOfSucceededTests(50).hasNumberOfFailedTests(0);
	}

	@Test
	@DisplayName("should fail if no value of the type can satisfy the limit")
	void failsForLimitOutsideOfType() {
		ExecutionResults results = PioneerTestKit
				.executeTestMethodWithParameterTypes(RandomParameterTestCases.class, "tooLargeForByte", byte.class);

		assertThat(results)
				.hasSingleFailedTest()
				.withExceptionInstanceOf(ParameterResolutionException.class)
				.hasMessageContaining("Invalid range");
	}

	@Test
	@DisplayName("should allow limits that are wider than the range of the type")
	void allowsLimitsWiderThanType() {
		ExecutionResults results = PioneerTestKit
				.executeTestMethodWithParameterTypes(RandomParameterTestCases.class, "widerThanByte", byte.class,
					byte.class);

		assertThat(results).hasSingleSucceededTest();
	}

	@Test
	@DisplayName("should not exceed the limits when they have to be rounded for floating-point numbers")
	void roundingRespectsLimits() {
		ExecutionResults results = PioneerTestKit
				.executeTestMethodWithParameterTypes(RandomParameterTestCases.class, "roundedLimits", float.class,
					float.class, double.class, double.class);

		assertThat(results).hasNumberOfSucceededTests(50).hasNumberOfFailedTests(0);
	}

	@Test
	@DisplayName("should not fail when the types of fields refer to each other")
	void doesNotFailForCircularReference() {
		ExecutionResults results = PioneerTestKit
				.executeTestMethodWithParameterTypes(RandomParameterTestCases.class, "circularReference", Author.class);

		assertThat(results).hasSingleSucceededTest();
	}

	@Test
	@DisplayName("should not fail when the types of fields refer to each other when using setters")
	void doesNotFailForCircularReferenceWithSetters() {
		ExecutionResults results = PioneerTestKit
				.executeTestMethodWithParameterTypes(RandomParameterTestCases.class, "circularReferenceWithSetters",
					Parent.class);

		assertThat(results).hasSingleSucceededTest();
	}

	@Test
	@DisplayName("should instantiate all fields with the same type if they are not circular")
	void instantiatesTypeMultipleTimes() {
		ExecutionResults results = PioneerTestKit
				.executeTestMethodWithParameterTypes(RandomParameterTestCases.class, "sameTypeTwice", TwoSimples.class);

		assertThat(results).hasSingleSucceededTest();
	}

	@Test
	@DisplayName("should use the constraints of inherited fields for constructor parameters")
	void inheritedField() {
		ExecutionResults results = PioneerTestKit
				.executeTestMethodWithParameterTypes(RandomParameterTestCases.class, "inheritedFieldCase",
					Manager.class);

		assertThat(results).hasSingleSucceededTest();
	}

	@Test
	@DisplayName("should find inherited fields by index before the fields of the class")
	void inheritedFieldByIndex() {
		ExecutionResults results = PioneerTestKit
				.executeTestMethodWithParameterTypes(RandomParameterTestCases.class, "inheritedFieldByIndexCase",
					NamedManager.class);

		assertThat(results).hasSingleSucceededTest();
	}

	@Test
	@DisplayName("should not match inherited fields if the constructor only sets the fields of the class")
	void inheritedFieldNotInConstructor() {
		ExecutionResults results = PioneerTestKit
				.executeTestMethodWithParameterTypes(RandomParameterTestCases.class,
					"inheritedFieldNotInConstructorCase", NamelessManager.class);

		assertThat(results).hasSingleSucceededTest();
	}

	@Test
	@DisplayName("should set inherited fields that have setters")
	void inheritedSetters() {
		ExecutionResults results = PioneerTestKit
				.executeTestMethodWithParameterTypes(RandomParameterTestCases.class, "inheritedSettersCase",
					ManagerWithSetters.class);

		assertThat(results).hasSingleSucceededTest();
	}

	@Test
	@DisplayName("should set inherited fields if the class does not declare any")
	void onlyInheritedSetters() {
		ExecutionResults results = PioneerTestKit
				.executeTestMethodWithParameterTypes(RandomParameterTestCases.class, "onlyInheritedSettersCase",
					EmptyWithSetters.class);

		assertThat(results).hasSingleSucceededTest();
	}

	@Test
	@DisplayName("should not set fields that are inherited from JDK classes")
	void setterOfJdkClass() {
		ExecutionResults results = PioneerTestKit
				.executeTestMethodWithParameterTypes(RandomParameterTestCases.class, "setterOfJdkClassCase",
					CustomException.class);

		assertThat(results).hasSingleSucceededTest();
	}

	@Test
	@DisplayName("should generate constructor parameters without a matching field")
	void parameterWithoutField() {
		ExecutionResults results = PioneerTestKit
				.executeTestMethodWithParameterTypes(RandomParameterTestCases.class, "parameterWithoutFieldCase",
					WithoutMatchingField.class);

		assertThat(results).hasSingleSucceededTest();
	}

	@Test
	@DisplayName("should use the constructor with the fewest parameters that sets all fields")
	void multipleConstructors() {
		ExecutionResults results = PioneerTestKit
				.executeTestMethodWithParameterTypes(RandomParameterTestCases.class, "multipleConstructorsCase",
					MultipleConstructors.class);

		assertThat(results).hasSingleSucceededTest();
	}

	@Test
	@DisplayName("should use setters instead of a copy constructor")
	void copyConstructorWithSetters() {
		ExecutionResults results = PioneerTestKit
				.executeTestMethodWithParameterTypes(RandomParameterTestCases.class, "copyConstructorWithSettersCase",
					CopyWithSetters.class);

		assertThat(results).hasSingleSucceededTest();
	}

	@Test
	@DisplayName("should prefer other constructors over a copy constructor")
	void copyConstructor() {
		ExecutionResults results = PioneerTestKit
				.executeTestMethodWithParameterTypes(RandomParameterTestCases.class, "copyConstructorCase",
					CopyManager.class);

		assertThat(results).hasSingleSucceededTest();
	}

	static class RandomParameterTestCases {

		@Test
		void allSupportedTypes(@Random SupportedTypes supportedTypes) {
			Assertions.assertThat(supportedTypes).usingRecursiveAssertion().hasNoNullFields();
		}

		@Test
		void primitive(@Random(seed = 11) @Min(100) @Max(101) int primitive) {
			Assertions.assertThat(primitive).isBetween(100, 101);
		}

		@Test
		void randomString(@Random String randomString) {
			Assertions.assertThat(randomString).isNotBlank().hasSizeBetween(3, 10);
		}

		@Test
		void simpleType(@Random Simple simple) {
			Assertions.assertThat(simple).usingRecursiveAssertion().hasNoNullFields();
			Assertions.assertThat(simple.getI()).isBetween(1, 1000);
			Assertions.assertThat(simple.isBool()).isFalse();
		}

		@Test
		void complexType(@Random Complex complex) {
			Assertions.assertThat(complex).usingRecursiveAssertion().hasNoNullFields();
			Assertions.assertThat(complex.getSimple().getI()).isBetween(1, 1000);
			Assertions.assertThat(complex.getSimple().isBool()).isFalse();
		}

		@Test
		void fieldsByName(@Random ByName byName) {
			Assertions.assertThat(byName).usingRecursiveAssertion().hasNoNullFields();
		}

		@Test
		void fieldsByIndex(@Random ByIndex byIndex) {
			Assertions.assertThat(byIndex).usingRecursiveAssertion().hasNoNullFields();
		}

		@Test
		void withSetters(@Random WithSetters withSetters) {
			Assertions.assertThat(withSetters).hasNoNullFieldsOrProperties();
		}

		@Test
		void cantBeBoth(@Random @AssertFalse @AssertTrue boolean b) {
			// always fails
		}

		@Test
		void cantBeInRange(@Random @Min(200) @Max(100) int i) {
			// always fails
		}

		@Test
		void cantBeNegative(@Random @Min(5) @Max(10) @Negative int i) {
			// always fails
		}

		@Test
		void onlyZero(@Random @Min(0) @NegativeOrZero int i) {
			Assertions.assertThat(i).isZero();
		}

		@RepeatedTest(50)
		void negativeOrZero(@Random @Min(-1) @NegativeOrZero double d, @Random @Min(-1) @NegativeOrZero float f) {
			Assertions.assertThat(d).isBetween(-1.0, 0.0);
			Assertions.assertThat(f).isBetween(-1.0f, 0.0f);
		}

		@RepeatedTest(50)
		void lowerCaseLetter(@Random char c) {
			Assertions.assertThat(c).isBetween('a', 'z');
		}

		@Test
		void onlyMinimumSize(@Random(seed = 11) @Size(min = 20) String string) {
			Assertions.assertThat(string).hasSizeBetween(20, 30);
		}

		@Test
		void maximumValues(@Random @Min(Byte.MAX_VALUE) byte b, @Random @Min(Short.MAX_VALUE) short s,
				@Random @Min(Integer.MAX_VALUE) int i, @Random @Min(Long.MAX_VALUE) long l,
				@Random @Min(Long.MAX_VALUE) BigDecimal bd) {
			Assertions.assertThat(b).isEqualTo(Byte.MAX_VALUE);
			Assertions.assertThat(s).isEqualTo(Short.MAX_VALUE);
			Assertions.assertThat(i).isEqualTo(Integer.MAX_VALUE);
			Assertions.assertThat(l).isEqualTo(Long.MAX_VALUE);
			Assertions.assertThat(bd).isEqualTo(BigDecimal.valueOf(Long.MAX_VALUE));
		}

		@Test
		void singleValue(@Random @Min(5) @Max(5) int i, @Random @Min(-5) @Max(-5) long l,
				@Random @Min('b') @Max('b') char c, @Random @Min(-5) @Max(-5) double d, @Random @Min(5) @Max(5) float f,
				@Random @Min(0) @NegativeOrZero double zero) {
			Assertions.assertThat(i).isEqualTo(5);
			Assertions.assertThat(l).isEqualTo(-5L);
			Assertions.assertThat(c).isEqualTo('b');
			Assertions.assertThat(d).isEqualTo(-5.0);
			Assertions.assertThat(f).isEqualTo(5.0f);
			Assertions.assertThat(zero).isZero();
		}

		@RepeatedTest(50)
		@Random.Seed(1)
		void fractions(@Random @Positive @Max(1) double positive, @Random @Positive @Max(1) float positiveFloat,
				@Random @Min(-1) @Negative double negative, @Random @Min(-1) @Negative float negativeFloat) {
			Assertions.assertThat(positive).isStrictlyBetween(0.0, 1.0);
			Assertions.assertThat(positiveFloat).isStrictlyBetween(0.0f, 1.0f);
			Assertions.assertThat(negative).isStrictlyBetween(-1.0, 0.0);
			Assertions.assertThat(negativeFloat).isStrictlyBetween(-1.0f, 0.0f);
		}

		@Test
		void cantBePositive(@Random @Positive @Max(0) double d) {
			// always fails
		}

		@Test
		void staticFieldWithSetters(@Random StaticFieldWithSetters random) {
			Assertions.assertThat(random.value).isNotBlank();
		}

		@Test
		void selfReferenceWithSetters(@Random SelfRefWithSetters random) {
			Assertions.assertThat(random.value).isNotBlank();
			Assertions.assertThat(random.selfRef).isNull();
		}

		@Test
		void bigInteger(@Random BigInteger number, @Random @Min(5) @Max(5) BigInteger five) {
			Assertions.assertThat(number).isNotNull();
			Assertions.assertThat(five).isEqualTo(5);
		}

		@Test
		void repeatedLimits(@Random @Min(5) @Min(10) @Max(10) @Max(20) int i) {
			Assertions.assertThat(i).isEqualTo(10);
		}

		@RepeatedTest(50)
		void otherCharacters(@Random @Min('A') @Max('Z') char upperCase, @Random @Max('Z') char onlyMax,
				@Random @Min('~') char onlyMin) {
			Assertions.assertThat(upperCase).isBetween('A', 'Z');
			Assertions.assertThat(onlyMax).isLessThanOrEqualTo('Z');
			Assertions.assertThat(onlyMin).isGreaterThanOrEqualTo('~');
		}

		@Test
		void tooLargeForByte(@Random @Min(128) byte b) {
			// always fails
		}

		@Test
		void widerThanByte(@Random @Min(127) @Max(1000) byte max, @Random @Min(-1000) @Max(-128) byte min) {
			Assertions.assertThat(max).isEqualTo(Byte.MAX_VALUE);
			Assertions.assertThat(min).isEqualTo(Byte.MIN_VALUE);
		}

		// the odd limits can't be represented by the type and would be rounded to a number outside of the range
		@RepeatedTest(50)
		void roundedLimits(@Random @Min(16777218) @Max(16777219) float floatMax,
				@Random @Min(16777217) @Max(16777218) float floatMin,
				@Random @Min(9007199254740994L) @Max(9007199254740995L) double doubleMax,
				@Random @Min(9007199254740993L) @Max(9007199254740994L) double doubleMin) {
			Assertions.assertThat(floatMax).isEqualTo(16777218f);
			Assertions.assertThat(floatMin).isEqualTo(16777218f);
			Assertions.assertThat(doubleMax).isEqualTo(9007199254740994d);
			Assertions.assertThat(doubleMin).isEqualTo(9007199254740994d);
		}

		@Test
		void circularReference(@Random Author author) {
			Assertions.assertThat(author.book).isNotNull();
			Assertions.assertThat(author.book.title).isNotBlank();
			Assertions.assertThat(author.book.author).isNull();
		}

		@Test
		void circularReferenceWithSetters(@Random Parent parent) {
			Assertions.assertThat(parent.child).isNotNull();
			Assertions.assertThat(parent.child.name).isNotBlank();
			Assertions.assertThat(parent.child.parent).isNull();
		}

		@Test
		void sameTypeTwice(@Random TwoSimples random) {
			Assertions.assertThat(random.first).isNotNull();
			Assertions.assertThat(random.second).isNotNull();
		}

		@Test
		void inheritedFieldCase(@Random Manager random) {
			Assertions.assertThat(random.age).isEqualTo(5);
			Assertions.assertThat(random.department).isNotBlank();
		}

		@Test
		void inheritedFieldByIndexCase(@Random NamedManager random) {
			Assertions.assertThat(random.name).hasSize(20);
			// not constrained, so the default length applies
			Assertions.assertThat(random.department).hasSizeBetween(3, 10);
		}

		@Test
		void inheritedFieldNotInConstructorCase(@Random NamelessManager random) {
			Assertions.assertThat(random.name).isEqualTo("fixed");
			Assertions.assertThat(random.department).hasSize(20);
		}

		@Test
		void inheritedSettersCase(@Random ManagerWithSetters random) {
			Assertions.assertThat(random.department).isNotBlank();
			Assertions.assertThat(random.name).isNotBlank();
			Assertions.assertThat(random.internal).isNull();
		}

		@Test
		void onlyInheritedSettersCase(@Random EmptyWithSetters random) {
			Assertions.assertThat(random.name).isNotBlank();
		}

		@Test
		void setterOfJdkClassCase(@Random CustomException random) {
			Assertions.assertThat(random.value).isNotBlank();
		}

		@Test
		void parameterWithoutFieldCase(@Random WithoutMatchingField random) {
			Assertions.assertThat(random.value).isNotBlank();
		}

		@Test
		void multipleConstructorsCase(@Random MultipleConstructors random) {
			Assertions.assertThat(random.value).isNotBlank();
			Assertions.assertThat(random.constructor).isEqualTo("smaller");
		}

		@Test
		void copyConstructorWithSettersCase(@Random CopyWithSetters random) {
			Assertions.assertThat(random.value).isNotBlank();
		}

		@Test
		void copyConstructorCase(@Random CopyManager random) {
			Assertions.assertThat(random.age).isEqualTo(5);
			Assertions.assertThat(random.department).isNotBlank();
		}

		@Test
		void staticFieldByIndex(@Random StaticFieldByIndex random) {
			Assertions.assertThat(random.one).hasSize(20);
			// not constrained, so the default length applies
			Assertions.assertThat(random.two).hasSizeBetween(3, 10);
		}

		@Test
		void staticFieldByType(@Random StaticFieldByType random) {
			Assertions.assertThat(random.one).hasSize(20);
		}

		@Test
		void selfReference(@Random SelfRef ref) {
			Assertions.assertThat(ref).isNotNull();
		}

		@Test
		void enumInjection(@Random Gender gender) {
			Assertions.assertThat(gender).isNotNull();
		}

		@Test
		void inheritanceTest(@Random Number number) {
			Assertions.assertThat(number).isNotNull();
		}

	}

	enum Gender {
		MALE, FEMALE
	}

	public static class SelfRef {

		private SelfRef selfRef;

		public SelfRef(SelfRef selfRef) {
			this.selfRef = selfRef;
		}

		public SelfRef getSelfRef() {
			return selfRef;
		}

		public void setSelfRef(SelfRef selfRef) {
			this.selfRef = selfRef;
		}

	}

	public static class Simple {

		@Min(1)
		@Max(1000)
		private final int i;

		@AssertFalse
		private final boolean bool;

		public Simple(int i, boolean bool) {
			this.i = i;
			this.bool = bool;
		}

		public int getI() {
			return i;
		}

		public boolean isBool() {
			return bool;
		}

	}

	public static class Complex {

		private final Simple simple;
		private final double d;

		public Complex(Simple simple, double d) {
			this.simple = simple;
			this.d = d;
		}

		public Simple getSimple() {
			return simple;
		}

		public double getD() {
			return d;
		}

	}

	public static class WithSetters {

		private boolean bool;

		public boolean isBool() {
			return bool;
		}

		public void setBool(boolean bool) {
			this.bool = bool;
		}

	}

	public static class SupportedTypes {

		private final int i;
		private final double d;
		private final boolean b;
		private final float f;
		private final long l;
		private final short s;
		private final char c;
		private final byte by;
		private final BigDecimal bd;

		public SupportedTypes(int i, double d, boolean b, float f, long l, short s, char c, byte by, BigDecimal bd) {
			this.i = i;
			this.d = d;
			this.b = b;
			this.f = f;
			this.l = l;
			this.s = s;
			this.c = c;
			this.by = by;
			this.bd = bd;
		}

		public int getI() {
			return i;
		}

		public double getD() {
			return d;
		}

		public boolean isB() {
			return b;
		}

		public float getF() {
			return f;
		}

		public long getL() {
			return l;
		}

		public short getS() {
			return s;
		}

		public char getC() {
			return c;
		}

		public byte getBy() {
			return by;
		}

		public BigDecimal getBd() {
			return bd;
		}

	}

	public static class ByName {

		private final int three;
		private final String one;
		private final String two;

		public ByName(int three, String one, String two) {
			this.one = one;
			this.two = two;
			this.three = three;
		}

		public String getOne() {
			return one;
		}

		public String getTwo() {
			return two;
		}

		public int getThree() {
			return three;
		}

	}

	public static class ByIndex {

		private final String one;
		private final String two;

		public ByIndex(String a, String b) {
			this.one = a;
			this.two = b;
		}

		public String getOne() {
			return one;
		}

		public String getTwo() {
			return two;
		}

	}

	public static class StaticFieldByIndex {

		static final String CONSTANT = "constant";

		@Size(min = 20, max = 20)
		private final String one;
		private final String two;

		public StaticFieldByIndex(String a, String b) {
			this.one = a;
			this.two = b;
		}

	}

	public static class StaticFieldByType {

		static final String CONSTANT = "constant";

		private final int number;
		@Size(min = 20, max = 20)
		private final String one;

		public StaticFieldByType(String a, int b) {
			this.one = a;
			this.number = b;
		}

		public int getNumber() {
			return number;
		}

	}

	public static class StaticFieldWithSetters {

		static final String CONSTANT = "constant";

		private String value;

		public StaticFieldWithSetters() {
		}

		public void setValue(String value) {
			this.value = value;
		}

	}

	public static class Author {

		private final Book book;

		public Author(Book book) {
			this.book = book;
		}

	}

	public static class Book {

		private final String title;
		private final Author author;

		public Book(String title, Author author) {
			this.title = title;
			this.author = author;
		}

	}

	public static class Parent {

		private Child child;

		public Parent() {
		}

		public void setChild(Child child) {
			this.child = child;
		}

	}

	public static class Child {

		private String name;
		private Parent parent;

		public Child() {
		}

		public void setName(String name) {
			this.name = name;
		}

		public void setParent(Parent parent) {
			this.parent = parent;
		}

	}

	public static class WithAge {

		@Min(5)
		@Max(5)
		final int age;

		public WithAge(int age) {
			this.age = age;
		}

	}

	public static class Manager extends WithAge {

		private final String department;

		public Manager(int a, String b) {
			super(a);
			this.department = b;
		}

	}

	public static class WithName {

		@Size(min = 20, max = 20)
		final String name;

		public WithName(String name) {
			this.name = name;
		}

	}

	public static class NamedManager extends WithName {

		private final String department;

		public NamedManager(String a, String b) {
			super(a);
			this.department = b;
		}

	}

	public static class NamelessManager extends WithName {

		@Size(min = 20, max = 20)
		private final String department;

		public NamelessManager(String a) {
			super("fixed");
			this.department = a;
		}

	}

	public static class NameWithSetter {

		String name;
		String internal;

		public void setName(String name) {
			this.name = name;
		}

	}

	public static class ManagerWithSetters extends NameWithSetter {

		private String department;

		public ManagerWithSetters() {
		}

		public void setDepartment(String department) {
			this.department = department;
		}

	}

	public static class EmptyWithSetters extends NameWithSetter {

		public EmptyWithSetters() {
		}

	}

	public static class CustomException extends RuntimeException {

		private static final long serialVersionUID = 1L;

		private String value;

		public CustomException() {
		}

		public void setValue(String value) {
			this.value = value;
		}

	}

	public static class WithoutMatchingField {

		private final String value;

		public WithoutMatchingField(int number, boolean bool) {
			this.value = number + " " + bool;
		}

	}

	public static class MultipleConstructors {

		private final String value;
		private final String constructor;

		public MultipleConstructors(String value, String constructor, int number) {
			this.value = value;
			this.constructor = "larger";
		}

		public MultipleConstructors(String value, String constructor) {
			this.value = value;
			this.constructor = "smaller";
		}

	}

	public static class CopyWithSetters {

		private String value;

		public CopyWithSetters(CopyWithSetters other) {
			this.value = other.value;
		}

		public CopyWithSetters() {
		}

		public void setValue(String value) {
			this.value = value;
		}

	}

	public static class CopyManager extends WithAge {

		private final String department;

		public CopyManager(CopyManager other) {
			super(other.age);
			this.department = other.department;
		}

		public CopyManager(int age, String department) {
			super(age);
			this.department = department;
		}

	}

	public static class TwoSimples {

		private final Simple first;
		private final Simple second;

		public TwoSimples(Simple first, Simple second) {
			this.first = first;
			this.second = second;
		}

	}

	public static class SelfRefWithSetters {

		private String value;
		private SelfRefWithSetters selfRef;

		public SelfRefWithSetters() {
		}

		public void setValue(String value) {
			this.value = value;
		}

		public void setSelfRef(SelfRefWithSetters selfRef) {
			this.selfRef = selfRef;
		}

	}

}
