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

import java.io.IOException;
import java.nio.file.AccessDeniedException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.PosixFileAttributeView;
import java.nio.file.attribute.PosixFilePermission;
import java.util.Set;

class PathDeleter extends SimpleFileVisitor<Path> {

	static final PathDeleter INSTANCE = new PathDeleter();

	private PathDeleter() {
		// private constructor to prevent instantiation of utility class
	}

	@Override
	public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
		try {
			restoreOwnerPermissions(dir);
		}
		catch (IOException ignored) {
			// An accessible directory may be deletable even if its owner permissions cannot be changed.
		}
		return FileVisitResult.CONTINUE;
	}

	@Override
	public FileVisitResult visitFileFailed(Path file, IOException exc) throws IOException {
		// walkFileTree opens directories before preVisitDirectory, so retry inaccessible directories.
		if (exc instanceof AccessDeniedException && Files.isDirectory(file, LinkOption.NOFOLLOW_LINKS)
				&& restoreOwnerPermissions(file)) {
			Files.walkFileTree(file, this);
			return FileVisitResult.CONTINUE;
		}
		throw exc;
	}

	private static boolean restoreOwnerPermissions(Path dir) throws IOException {
		PosixFileAttributeView view = Files.getFileAttributeView(dir, PosixFileAttributeView.class);
		if (view == null)
			return false;
		Set<PosixFilePermission> permissions = view.readAttributes().permissions();
		boolean changed = permissions.add(PosixFilePermission.OWNER_READ);
		changed |= permissions.add(PosixFilePermission.OWNER_WRITE);
		changed |= permissions.add(PosixFilePermission.OWNER_EXECUTE);
		if (changed)
			view.setPermissions(permissions);
		return changed;
	}

	@Override
	public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
		Files.deleteIfExists(file);
		return FileVisitResult.CONTINUE;
	}

	@Override
	public FileVisitResult postVisitDirectory(Path dir, IOException exc) throws IOException {
		if (exc != null)
			throw exc;
		Files.deleteIfExists(dir);
		return FileVisitResult.CONTINUE;
	}

}
