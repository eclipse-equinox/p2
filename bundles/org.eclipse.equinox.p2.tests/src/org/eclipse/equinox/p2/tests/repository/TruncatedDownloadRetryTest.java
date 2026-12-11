/*******************************************************************************
 * Copyright (c) 2026 Aleksandar Kurtakov and others.
 *
 * This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which accompanies this distribution, and is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 * Contributors:
 *     Aleksandar Kurtakov - initial API and implementation
 *******************************************************************************/
package org.eclipse.equinox.p2.tests.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import java.io.EOFException;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.net.SocketException;
import java.net.URI;
import java.util.concurrent.atomic.AtomicInteger;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Status;
import org.eclipse.equinox.internal.p2.transport.ecf.RepositoryTransport;
import org.eclipse.equinox.p2.repository.artifact.IArtifactRepository;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

/**
 * Tests which download failures {@link RepositoryTransport} marks for retry.
 * A connection closed while the response body is being read, as reported by
 * the JDK HTTP client, has to be retried like other transient network errors.
 */
public class TruncatedDownloadRetryTest {

	private static final AtomicInteger COUNTER = new AtomicInteger();

	/** The test runtime may set the retry property globally, so restore it afterwards. */
	private String previousRetry;

	@Before
	public void enableRetry() {
		previousRetry = System.setProperty(RepositoryTransport.TIMEOUT_RETRY, "2"); //$NON-NLS-1$
	}

	@After
	public void restoreRetry() {
		if (previousRetry == null) {
			System.clearProperty(RepositoryTransport.TIMEOUT_RETRY);
		} else {
			System.setProperty(RepositoryTransport.TIMEOUT_RETRY, previousRetry);
		}
	}

	/** Retry counters are kept per URI, so every test uses a fresh one. */
	private static URI newUri() {
		return URI.create("https://example.org/repository/plugins/artifact_" + COUNTER.incrementAndGet() + ".jar"); //$NON-NLS-1$ //$NON-NLS-2$
	}

	/** The exception the JDK HTTP client throws for a truncated response body. */
	private static IOException jdkTruncatedBody() {
		return new IOException("closed", new EOFException("EOF reached while reading")); //$NON-NLS-1$ //$NON-NLS-2$
	}

	@Test
	public void testTruncatedBodyIsRetried() {
		assertEquals(IArtifactRepository.CODE_RETRY,
				RepositoryTransport.forException(jdkTruncatedBody(), newUri()).getCode());
	}

	@Test
	public void testTruncatedBodyWrappedInCoreExceptionIsRetried() {
		CoreException wrapped = new CoreException(Status.error("Unable to read repository", jdkTruncatedBody())); //$NON-NLS-1$
		assertEquals(IArtifactRepository.CODE_RETRY, RepositoryTransport.forException(wrapped, newUri()).getCode());
	}

	@Test
	public void testNestedSocketExceptionIsRetried() {
		IOException e = new IOException("transfer failed", new SocketException("Connection reset")); //$NON-NLS-1$ //$NON-NLS-2$
		assertEquals(IArtifactRepository.CODE_RETRY, RepositoryTransport.forException(e, newUri()).getCode());
	}

	@Test
	public void testRetriesAreLimited() {
		URI uri = newUri();
		assertEquals(IArtifactRepository.CODE_RETRY, RepositoryTransport.forException(jdkTruncatedBody(), uri).getCode());
		assertEquals(IArtifactRepository.CODE_RETRY, RepositoryTransport.forException(jdkTruncatedBody(), uri).getCode());
		IStatus third = RepositoryTransport.forException(jdkTruncatedBody(), uri);
		assertNotEquals(IArtifactRepository.CODE_RETRY, third.getCode());
	}

	@Test
	public void testNoRetryWhenDisabled() {
		System.clearProperty(RepositoryTransport.TIMEOUT_RETRY);
		assertNotEquals(IArtifactRepository.CODE_RETRY,
				RepositoryTransport.forException(jdkTruncatedBody(), newUri()).getCode());
	}

	@Test
	public void testUnrelatedIOExceptionIsNotRetried() {
		assertNotEquals(IArtifactRepository.CODE_RETRY,
				RepositoryTransport.forException(new IOException("bad data"), newUri()).getCode()); //$NON-NLS-1$
	}

	@Test
	public void testFileNotFoundIsNotRetried() {
		assertNotEquals(IArtifactRepository.CODE_RETRY,
				RepositoryTransport.forException(new FileNotFoundException(), newUri()).getCode());
	}
}
