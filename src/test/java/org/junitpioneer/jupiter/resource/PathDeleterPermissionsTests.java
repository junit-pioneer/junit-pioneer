/*
 * Copyright 2016-2023 the original author or authors.
 *
 * All rights reserved. This program and the accompanying materials are
 * made available under the terms of the Eclipse Public License v2.0 which
 * accompanies this distribution and is available at
 *
 * http://www.eclipse.org/legal/epl-v20.html
 */

package org.junitpioneer.jupiter.resource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.nio.file.AccessDeniedException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.PosixFileAttributeView;
import java.nio.file.attribute.PosixFileAttributes;
import java.nio.file.attribute.PosixFilePermissions;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

class PathDeleterPermissionsTests {

	@Test
	void continuesVisitingWhenChangingPermissionsIsDenied(@TempDir Path dir) throws Exception {
		PosixFileAttributeView view = mock(PosixFileAttributeView.class);
		PosixFileAttributes attributes = mock(PosixFileAttributes.class);
		when(view.readAttributes()).thenReturn(attributes);
		when(attributes.permissions()).thenReturn(PosixFilePermissions.fromString("r-xr-xr-x"));
		Mockito
				.doThrow(new AccessDeniedException("directory"))
				.when(view)
				.setPermissions(PosixFilePermissions.fromString("rwxr-xr-x"));
		try (MockedStatic<Files> files = Mockito.mockStatic(Files.class, Mockito.CALLS_REAL_METHODS)) {
			files.when(() -> Files.getFileAttributeView(dir, PosixFileAttributeView.class)).thenReturn(view);
			assertThat(PathDeleter.INSTANCE.preVisitDirectory(dir, mock(BasicFileAttributes.class)))
					.isEqualTo(FileVisitResult.CONTINUE);
		}
	}

	@Test
	void deletesDirectoriesWithoutOwnerPermissions(@TempDir Path tempDir) throws Exception {
		assumeTrue(Files.getFileAttributeView(tempDir, PosixFileAttributeView.class) != null);
		Path root = Files.createDirectory(tempDir.resolve("root"));
		Path nested = Files.createDirectory(root.resolve("nested"));
		Files.createFile(nested.resolve("file"));
		Files.setPosixFilePermissions(nested, PosixFilePermissions.fromString("---------"));
		try {
			assumeTrue(!Files.isReadable(nested), "test requires a user that cannot bypass permissions");
			Files.walkFileTree(root, PathDeleter.INSTANCE);
			assertThat(root).doesNotExist();
		}
		finally {
			if (Files.exists(nested))
				Files.setPosixFilePermissions(nested, PosixFilePermissions.fromString("rwx------"));
		}
	}

	@Test
	void deletesDirectoryWithoutWritePermission(@TempDir Path tempDir) throws Exception {
		assumeTrue(Files.getFileAttributeView(tempDir, PosixFileAttributeView.class) != null);
		Path root = Files.createDirectory(tempDir.resolve("root"));
		Files.createFile(root.resolve("file"));
		Files.setPosixFilePermissions(root, PosixFilePermissions.fromString("r-x------"));
		try {
			assumeTrue(!Files.isWritable(root), "test requires a user that cannot bypass permissions");
			Files.walkFileTree(root, PathDeleter.INSTANCE);
			assertThat(root).doesNotExist();
		}
		finally {
			if (Files.exists(root))
				Files.setPosixFilePermissions(root, PosixFilePermissions.fromString("rwx------"));
		}
	}

	@Test
	void doesNotTraverseSymbolicLinks(@TempDir Path tempDir) throws Exception {
		assumeTrue(Files.getFileAttributeView(tempDir, PosixFileAttributeView.class) != null);
		Path outside = Files.createDirectory(tempDir.resolve("outside"));
		Path outsideFile = Files.createFile(outside.resolve("file"));
		var outsidePermissions = Files.getPosixFilePermissions(outside);
		Path root = Files.createDirectory(tempDir.resolve("root"));
		Files.createSymbolicLink(root.resolve("link"), outside);
		Files.walkFileTree(root, PathDeleter.INSTANCE);
		assertThat(root).doesNotExist();
		assertThat(outsideFile).exists();
		assertThat(Files.getPosixFilePermissions(outside)).isEqualTo(outsidePermissions);
	}

}
