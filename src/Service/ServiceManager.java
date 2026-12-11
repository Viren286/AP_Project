package Service;

/**
 * ServiceManager - Centralized management of all services
 * WHEN USED: Frontend initialization, provides single point of access to all services
 *
 * This class ensures:
 * 1. All services are properly initialized
 * 2. MaintenanceService is injected into services that need it
 * 3. Services share the same AuthService instance for session management
 */
public class ServiceManager {
    private static ServiceManager instance;

    // All services
    private AuthService authService;
    private MaintenanceService maintenanceService;
    private CourseService courseService;
    private GradeService gradeService;
    private ExportService exportService;

    /**
     * Private constructor - Singleton pattern
     * Initializes all services and sets up dependencies
     */
    private ServiceManager() {
        // Step 1: Initialize AuthService (needed by MaintenanceService)
        this.authService = new AuthService();

        // Step 2: Initialize MaintenanceService (needs AuthService)
        this.maintenanceService = new MaintenanceService(authService);

        // Step 3: Initialize CourseService
        this.courseService = new CourseService();
        this.courseService.setMaintenanceService(maintenanceService);

        // Step 4: Initialize GradeService
        this.gradeService = new GradeService();
        this.gradeService.setMaintenanceService(maintenanceService);

        // Step 5: Initialize ExportService
        this.exportService = new ExportService();

        System.out.println("ServiceManager initialized - All services ready");
    }

    /**
     * Get singleton instance
     * WHEN USED: Everywhere in frontend to access services
     *
     * @return ServiceManager instance
     */
    public static ServiceManager getInstance() {
        if (instance == null) {
            instance = new ServiceManager();
        }
        return instance;
    }

    /**
     * Get AuthService
     * WHEN USED: Login, logout, registration, session management
     *
     * @return AuthService instance
     */
    public AuthService getAuthService() {
        return authService;
    }

    /**
     * Get MaintenanceService
     * WHEN USED: Admin toggling maintenance mode, checking if operations allowed
     *
     * @return MaintenanceService instance
     */
    public MaintenanceService getMaintenanceService() {
        return maintenanceService;
    }

    /**
     * Get CourseService
     * WHEN USED: Course operations, enrollment, catalog
     *
     * @return CourseService instance
     */
    public CourseService getCourseService() {
        return courseService;
    }

    /**
     * Get GradeService
     * WHEN USED: Grade operations, GPA calculation, transcripts
     *
     * @return GradeService instance
     */
    public GradeService getGradeService() {
        return gradeService;
    }

    /**
     * Get ExportService
     * WHEN USED: Exporting transcripts, grade lists, course lists
     *
     * @return ExportService instance
     */
    public ExportService getExportService() {
        return exportService;
    }

    /**
     * Reset all services (useful for testing or re-initialization)
     * WHEN USED: During logout, application restart
     */
    public void resetServices() {
        instance = null;
        System.out.println("ServiceManager reset - All services cleared");
    }
}