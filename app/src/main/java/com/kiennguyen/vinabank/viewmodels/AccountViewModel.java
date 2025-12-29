package com.kiennguyen.vinabank.viewmodels;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import com.kiennguyen.vinabank.models.BankAccount;
import com.kiennguyen.vinabank.models.Transaction;
import com.kiennguyen.vinabank.repositories.AccountRepository;
import com.kiennguyen.vinabank.repositories.TransactionRepository;
import java.util.List;

public class AccountViewModel extends ViewModel {
    
    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    
    private final MutableLiveData<BankAccount> currentAccount = new MutableLiveData<>();
    private final MutableLiveData<List<BankAccount>> userAccounts = new MutableLiveData<>();
    private final MutableLiveData<List<Transaction>> transactions = new MutableLiveData<>();
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();
    private final MutableLiveData<Boolean> isLoading = new MutableLiveData<>(false);
    private final MutableLiveData<Double> monthlyProfit = new MutableLiveData<>();
    private final MutableLiveData<Double> monthlyPayment = new MutableLiveData<>();

    public AccountViewModel() {
        this.accountRepository = new AccountRepository();
        this.transactionRepository = new TransactionRepository();
    }

    // LiveData Getters
    public LiveData<BankAccount> getCurrentAccount() { return currentAccount; }
    public LiveData<List<BankAccount>> getUserAccounts() { return userAccounts; }
    public LiveData<List<Transaction>> getTransactions() { return transactions; }
    public LiveData<String> getErrorMessage() { return errorMessage; }
    public LiveData<Boolean> getIsLoading() { return isLoading; }
    public LiveData<Double> getMonthlyProfit() { return monthlyProfit; }
    public LiveData<Double> getMonthlyPayment() { return monthlyPayment; }

    /**
     * Load account by ID
     */
    public void loadAccount(String accountId) {
        isLoading.setValue(true);
        accountRepository.getAccountById(accountId, new AccountRepository.AccountCallback() {
            @Override
            public void onSuccess(BankAccount account) {
                currentAccount.setValue(account);
                isLoading.setValue(false);
                
                // Calculate additional data based on account type
                calculateAccountMetrics(account);
            }

            @Override
            public void onFailure(String error) {
                errorMessage.setValue(error);
                isLoading.setValue(false);
            }
        });
    }

    /**
     * Load all accounts for a user
     */
    public void loadUserAccounts(String userId) {
        isLoading.setValue(true);
        accountRepository.getAccountsByUserId(userId, new AccountRepository.AccountsCallback() {
            @Override
            public void onSuccess(List<BankAccount> accounts) {
                userAccounts.setValue(accounts);
                isLoading.setValue(false);
            }

            @Override
            public void onFailure(String error) {
                errorMessage.setValue(error);
                isLoading.setValue(false);
            }
        });
    }

    /**
     * Load transaction history for an account
     */
    public void loadTransactionHistory(String accountId) {
        isLoading.setValue(true);
        transactionRepository.getAllTransactionsForAccount(accountId, new TransactionRepository.TransactionsCallback() {
            @Override
            public void onSuccess(List<Transaction> transactionList) {
                transactions.setValue(transactionList);
                isLoading.setValue(false);
            }

            @Override
            public void onFailure(String error) {
                errorMessage.setValue(error);
                isLoading.setValue(false);
            }
        });
    }

    /**
     * Deposit money to account
     */
    public void deposit(String accountId, double amount) {
        isLoading.setValue(true);
        accountRepository.getAccountById(accountId, new AccountRepository.AccountCallback() {
            @Override
            public void onSuccess(BankAccount account) {
                double newBalance = account.getBalance() + amount;
                accountRepository.updateBalance(accountId, newBalance, new AccountRepository.AccountCallback() {
                    @Override
                    public void onSuccess(BankAccount updatedAccount) {
                        currentAccount.setValue(updatedAccount);
                        isLoading.setValue(false);
                    }

                    @Override
                    public void onFailure(String error) {
                        errorMessage.setValue(error);
                        isLoading.setValue(false);
                    }
                });
            }

            @Override
            public void onFailure(String error) {
                errorMessage.setValue(error);
                isLoading.setValue(false);
            }
        });
    }

    /**
     * Withdraw money from account
     */
    public void withdraw(String accountId, double amount) {
        isLoading.setValue(true);
        accountRepository.getAccountById(accountId, new AccountRepository.AccountCallback() {
            @Override
            public void onSuccess(BankAccount account) {
                if (account.getBalance() < amount) {
                    errorMessage.setValue("Insufficient balance");
                    isLoading.setValue(false);
                    return;
                }
                
                double newBalance = account.getBalance() - amount;
                accountRepository.updateBalance(accountId, newBalance, new AccountRepository.AccountCallback() {
                    @Override
                    public void onSuccess(BankAccount updatedAccount) {
                        currentAccount.setValue(updatedAccount);
                        isLoading.setValue(false);
                    }

                    @Override
                    public void onFailure(String error) {
                        errorMessage.setValue(error);
                        isLoading.setValue(false);
                    }
                });
            }

            @Override
            public void onFailure(String error) {
                errorMessage.setValue(error);
                isLoading.setValue(false);
            }
        });
    }

    /**
     * Update interest rate (for bank officers)
     */
    public void updateInterestRate(String accountId, double newRate) {
        isLoading.setValue(true);
        accountRepository.updateInterestRate(accountId, newRate, new AccountRepository.AccountCallback() {
            @Override
            public void onSuccess(BankAccount account) {
                currentAccount.setValue(account);
                calculateAccountMetrics(account);
                isLoading.setValue(false);
            }

            @Override
            public void onFailure(String error) {
                errorMessage.setValue(error);
                isLoading.setValue(false);
            }
        });
    }

    /**
     * Calculate monthly profit for savings account
     */
    private void calculateMonthlyProfit(BankAccount account) {
        if (account.getInterestRate() != null) {
            double yearlyProfit = account.getBalance() * (account.getInterestRate() / 100);
            double monthly = yearlyProfit / 12;
            monthlyProfit.setValue(monthly);
        }
    }

    /**
     * Calculate monthly payment for mortgage account
     */
    private void calculateMonthlyPayment(BankAccount account) {
        if (account.getMonthlyPayment() != null) {
            monthlyPayment.setValue(account.getMonthlyPayment());
        }
    }

    /**
     * Calculate account-specific metrics
     */
    private void calculateAccountMetrics(BankAccount account) {
        switch (account.getAccountType()) {
            case SAVING:
                calculateMonthlyProfit(account);
                break;
            case MORTGAGE:
                calculateMonthlyPayment(account);
                break;
            case CHECKING:
            default:
                // No special calculations for checking accounts
                break;
        }
    }

    /**
     * Create a new account (for bank officers)
     */
    public void createAccount(BankAccount account) {
        isLoading.setValue(true);
        accountRepository.createAccount(account, new AccountRepository.AccountCallback() {
            @Override
            public void onSuccess(BankAccount createdAccount) {
                currentAccount.setValue(createdAccount);
                isLoading.setValue(false);
            }

            @Override
            public void onFailure(String error) {
                errorMessage.setValue(error);
                isLoading.setValue(false);
            }
        });
    }

    /**
     * Create default checking account (Self-healing)
     */
    public void createDefaultCheckingAccount(String userId) {
        isLoading.setValue(true);
        
        // CHECK EXISTENCE FIRST
        accountRepository.getAccountsByUserId(userId, new AccountRepository.AccountsCallback() {
            @Override
            public void onSuccess(List<BankAccount> accounts) {
                boolean hasChecking = false;
                if (accounts != null) {
                    for (BankAccount acc : accounts) {
                        if (acc.getAccountType() == com.kiennguyen.vinabank.models.AccountType.CHECKING) {
                            hasChecking = true;
                            break;
                        }
                    }
                }

                if (hasChecking) {
                    // Already exists, just reload to update LiveData
                    userAccounts.setValue(accounts);
                    isLoading.setValue(false);
                } else {
                    // PROCEED TO CREATE
                    BankAccount account = new BankAccount();
                    account.setAccountId(java.util.UUID.randomUUID().toString());
                    account.setUserId(userId);
                    account.setAccountNumber("1900" + System.currentTimeMillis());
                    account.setAccountType(com.kiennguyen.vinabank.models.AccountType.CHECKING);
                    account.setBalance(0.0);
                    account.setCurrency("VND");
                    account.setActive(true);
                    account.setCreatedAt(new java.util.Date());

                    accountRepository.createAccount(account, new AccountRepository.AccountCallback() {
                        @Override
                        public void onSuccess(BankAccount createdAccount) {
                            // Refresh list
                            loadUserAccounts(userId);
                        }

                        @Override
                        public void onFailure(String error) {
                            errorMessage.setValue("Failed to create default account: " + error);
                            isLoading.setValue(false);
                        }
                    });
                }
            }

            @Override
            public void onFailure(String error) {
                errorMessage.setValue("Error checking accounts: " + error);
                isLoading.setValue(false);
            }
        });
    }

    public void deactivateAccount(String accountId) {
        isLoading.setValue(true);
        accountRepository.deactivateAccount(accountId, new AccountRepository.AccountCallback() {
            @Override
            public void onSuccess(BankAccount account) {
                currentAccount.setValue(null); // Account is gone from current view
                isLoading.setValue(false);
            }

            @Override
            public void onFailure(String error) {
                errorMessage.setValue(error);
                isLoading.setValue(false);
            }
        });
    }

    /**
     * Get account by account number
     */
    public void getAccountByNumber(String accountNumber) {
        isLoading.setValue(true);
        accountRepository.getAccountByAccountNumber(accountNumber, new AccountRepository.AccountCallback() {
            @Override
            public void onSuccess(BankAccount account) {
                currentAccount.setValue(account);
                isLoading.setValue(false);
            }

            @Override
            public void onFailure(String error) {
                errorMessage.setValue(error);
                isLoading.setValue(false);
            }
        });
    }
}
