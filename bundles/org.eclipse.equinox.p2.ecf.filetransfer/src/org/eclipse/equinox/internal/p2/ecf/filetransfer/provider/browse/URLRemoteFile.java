/****************************************************************************
 * Copyright (c) 2008 Composent, Inc. and others.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * Contributors:
 *    Composent, Inc. - initial API and implementation
 *
 * SPDX-License-Identifier: EPL-2.0
 *****************************************************************************/

package org.eclipse.equinox.internal.p2.ecf.filetransfer.provider.browse;

import java.net.MalformedURLException;
import java.net.URL;
import org.eclipse.core.runtime.Assert;
import org.eclipse.core.runtime.IAdapterManager;
import org.eclipse.equinox.internal.p2.ecf.filetransfer.IRemoteFile;
import org.eclipse.equinox.internal.p2.ecf.filetransfer.IRemoteFileAttributes;
import org.eclipse.equinox.internal.p2.ecf.filetransfer.IRemoteFileInfo;
import org.eclipse.equinox.internal.p2.ecf.filetransfer.identity.IFileID;
import org.eclipse.equinox.internal.p2.ecf.filetransfer.internal.Activator;

/**
 *
 */
public class URLRemoteFile implements IRemoteFile {

	IFileID fileID;

	long lastModified;
	long fileLength;
	IRemoteFileAttributes remoteFileAttributes;

	public URLRemoteFile(long lastModified, long fileLength, IFileID fileID) {
		this.lastModified = lastModified;
		this.fileLength = fileLength;
		Assert.isNotNull(fileID);
		this.fileID = fileID;
		remoteFileAttributes = new URLRemoteFileAttributes();
	}

	/* (non-Javadoc)
	 * @see org.eclipse.equinox.internal.p2.ecf.filetransfer.IRemoteFile#getID()
	 */
	@Override
	public IFileID getID() {
		return fileID;
	}

	/* (non-Javadoc)
	 * @see org.eclipse.equinox.internal.p2.ecf.filetransfer.IRemoteFile#getInfo()
	 */
	@Override
	public IRemoteFileInfo getInfo() {
		return new IRemoteFileInfo() {

			@Override
			public IRemoteFileAttributes getAttributes() {
				return remoteFileAttributes;
			}

			@Override
			public long getLastModified() {
				return lastModified;
			}

			@Override
			public long getLength() {
				return fileLength;
			}

			@Override
			public String getName() {
				URL url;
				String result = null;
				try {
					url = fileID.getURL();
					String path = url.getPath();
					int index = path.lastIndexOf("/"); //$NON-NLS-1$
					if (index == -1)
						return path;
					result = path.substring(index + 1);
					return result;
				} catch (MalformedURLException e) {
					return fileID.getName();
				}
			}

			@Override
			public boolean isDirectory() {
				try {
					return fileID.getURL().toString().endsWith("/"); //$NON-NLS-1$
				} catch (MalformedURLException e) {
					return false;
				}
			}

			@Override
			public void setAttributes(IRemoteFileAttributes attributes) {
				// Not supported
			}

			@Override
			public void setLastModified(long time) {
				// not supported
			}

			@Override
			public void setName(String name) {
				// not supported
			}
		};
	}

	/* (non-Javadoc)
	 * @see org.eclipse.core.runtime.IAdaptable#getAdapter(java.lang.Class)
	 */
	@Override
	public <T> T getAdapter(Class<T> adapter) {
		if (adapter == null)
			return null;
		if (adapter.isInstance(this))
			return adapter.cast(this);
		IAdapterManager adapterManager = Activator.getDefault().getAdapterManager();
		if (adapterManager == null)
			return null;
		return adapter.cast(adapterManager.loadAdapter(this, adapter.getName()));
	}

	/* (non-Javadoc)
	 * @see java.lang.Object#toString()
	 */
	@Override
	public String toString() {
		StringBuilder buf = new StringBuilder("URLRemoteFile["); //$NON-NLS-1$
		buf.append("id=").append(getID()).append(";"); //$NON-NLS-1$//$NON-NLS-2$
		buf.append("name=").append(getInfo().getName()).append(";"); //$NON-NLS-1$ //$NON-NLS-2$
		buf.append("isDir=").append(getInfo().isDirectory()).append(";"); //$NON-NLS-1$ //$NON-NLS-2$
		buf.append("length=").append(getInfo().getLength()).append(";"); //$NON-NLS-1$ //$NON-NLS-2$
		buf.append("lastMod=").append(getInfo().getLastModified()).append(";"); //$NON-NLS-1$ //$NON-NLS-2$
		buf.append("attr=").append(getInfo().getAttributes()).append("]"); //$NON-NLS-1$ //$NON-NLS-2$
		return buf.toString();
	}
}
