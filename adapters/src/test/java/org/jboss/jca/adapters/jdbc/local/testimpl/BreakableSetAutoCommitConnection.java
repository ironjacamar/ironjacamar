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
 * 02110-1301 USA, or see the FSF site: http://www.fsf.org.
 */
package org.jboss.jca.adapters.jdbc.local.testimpl;

import java.sql.SQLException;

/**
 * A MockConnection whose setAutoCommit() can be broken to simulate a broken physical connection.
 */
public class BreakableSetAutoCommitConnection extends MockConnection
{
   private volatile boolean autoCommitBroken = false;

   public BreakableSetAutoCommitConnection(String url)
   {
      super(url);
   }

   public void breakAutoCommit()
   {
      autoCommitBroken = true;
   }

   @Override
   public void setAutoCommit(boolean autoCommit) throws SQLException
   {
      if (autoCommitBroken)
         throw new SQLException("Physical connection is broken", "08S01");
   }
}
