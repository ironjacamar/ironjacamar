/*
 * IronJacamar, a Java EE Connector Architecture implementation
 * Copyright 2024, Red Hat Inc, and individual contributors
 * as indicated by the @author tags. See the copyright.txt file in the
 * distribution for a full listing of individual contributors.
 *
 * This is free software; you can redistribute it and/or modify it
 * under the terms of the GNU Lesser General Public License as
 * published by the Free Software Foundation; either version 2.1 of
 * the License, or (at your option) any later version.
 *
 * This software is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public
 * License along with this software; if not, write to the Free
 * Software Foundation, Inc., 51 Franklin St, Fifth Floor, Boston, MA
 * 02110-1601 USA, or see the FSF site: http://www.fsf.org.
 */
package org.jboss.jca.adapters.jdbc.local.testimpl;

import java.sql.Connection;
import java.sql.Driver;
import java.sql.DriverPropertyInfo;
import java.sql.SQLException;
import java.sql.SQLFeatureNotSupportedException;
import java.util.Properties;
import java.util.logging.Logger;

/**
 * Driver that returns BreakableSetAutoCommitConnection instances.
 * Tests can reach the last created connection via {@link #lastConnection}.
 */
public class BreakableSetAutoCommitDriver implements Driver
{
   public static volatile BreakableSetAutoCommitConnection lastConnection;

   @Override
   public Connection connect(String url, Properties info) throws SQLException
   {
      lastConnection = new BreakableSetAutoCommitConnection(url);
      return lastConnection;
   }

   @Override
   public boolean acceptsURL(String url) throws SQLException
   {
      return true;
   }

   @Override
   public DriverPropertyInfo[] getPropertyInfo(String url, Properties info) throws SQLException
   {
      return new DriverPropertyInfo[0];
   }

   @Override
   public int getMajorVersion()
   {
      return 1;
   }

   @Override
   public int getMinorVersion()
   {
      return 0;
   }

   @Override
   public boolean jdbcCompliant()
   {
      return false;
   }

   @Override
   public Logger getParentLogger() throws SQLFeatureNotSupportedException
   {
      return null;
   }
}
