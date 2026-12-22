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
package org.jboss.jca.adapters.jdbc.local;

import org.jboss.jca.adapters.jdbc.WrappedConnection;
import org.jboss.jca.adapters.jdbc.extensions.novendor.AlwaysExceptionSorter;
import org.jboss.jca.adapters.jdbc.local.testimpl.BreakableSetAutoCommitDriver;

import java.sql.SQLException;

import jakarta.resource.spi.ConnectionEvent;
import jakarta.resource.spi.ConnectionEventListener;
import jakarta.resource.spi.ManagedConnection;
import jakarta.resource.spi.security.PasswordCredential;
import javax.security.auth.Subject;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

/**
 * Verifies that a SQLException thrown from checkTransaction() (e.g. during deferred
 * setAutoCommit on a broken physical connection) is routed through connectionError()
 * so that listeners are notified and the exception sorter is consulted.
 *
 * Regression test for JBJCA-1548.
 */
public class CheckTransactionConnectionErrorTestCase
{
   private LocalManagedConnectionFactory mcf;
   private Subject subject;

   @Before
   public void setup()
   {
      mcf = new LocalManagedConnectionFactory();
      mcf.setDriverClass(BreakableSetAutoCommitDriver.class.getName());
      mcf.setExceptionSorterClassName(AlwaysExceptionSorter.class.getName());

      subject = new Subject();
      PasswordCredential pc = new PasswordCredential("test", "test".toCharArray());
      pc.setManagedConnectionFactory(mcf);
      subject.getPrivateCredentials().add(pc);
   }

   /**
    * When the physical connection is broken and checkTransaction() throws while applying
    * a deferred auto-commit change, connectionErrorOccurred must be fired on all listeners.
    */
   @Test
   public void testPrepareStatementCheckTransactionFiresConnectionError() throws Exception
   {
      assertCheckTransactionFiresConnectionError(handle -> handle.prepareStatement("SELECT 1"));
   }

   @Test
   public void testCreateStatementCheckTransactionFiresConnectionError() throws Exception
   {
      assertCheckTransactionFiresConnectionError(handle -> handle.createStatement());
   }

   @Test
   public void testPrepareCallCheckTransactionFiresConnectionError() throws Exception
   {
      assertCheckTransactionFiresConnectionError(handle -> handle.prepareCall("{call dummy()}"));
   }

   private void assertCheckTransactionFiresConnectionError(SqlRunnable action) throws Exception
   {
      ManagedConnection mc = mcf.createManagedConnection(subject, null);
      ErrorFiringListener listener = new ErrorFiringListener();
      mc.addConnectionEventListener(listener);

      WrappedConnection handle = (WrappedConnection) mc.getConnection(subject, null);

      // Defer the auto-commit change: jdbcAutoCommit=false, underlyingAutoCommit still true.
      // The physical con.setAutoCommit() will only be called inside checkTransaction().
      handle.setAutoCommit(false);

      // Now break the physical connection so that the deferred setAutoCommit() throws.
      BreakableSetAutoCommitDriver.lastConnection.breakAutoCommit();

      try
      {
         action.run(handle);
         Assert.fail("Expected SQLException from broken physical connection");
      }
      catch (SQLException expected)
      {
         // expected
      }

      Assert.assertTrue(
         "connectionErrorOccurred must be fired when checkTransaction() throws",
         listener.errorOccurred);
   }

   @FunctionalInterface
   private interface SqlRunnable
   {
      void run(WrappedConnection handle) throws SQLException;
   }

   private static class ErrorFiringListener implements ConnectionEventListener
   {
      volatile boolean errorOccurred = false;

      @Override
      public void connectionErrorOccurred(ConnectionEvent event)
      {
         errorOccurred = true;
      }

      @Override public void connectionClosed(ConnectionEvent event) {}
      @Override public void localTransactionStarted(ConnectionEvent event) {}
      @Override public void localTransactionCommitted(ConnectionEvent event) {}
      @Override public void localTransactionRolledback(ConnectionEvent event) {}
   }
}
