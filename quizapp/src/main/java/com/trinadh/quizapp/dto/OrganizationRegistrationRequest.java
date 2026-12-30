package com.trinadh.quizapp.dto;

import com.trinadh.quizapp.model.OrganizationType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.web.multipart.MultipartFile;

/** Public organization registration form (multipart/form-data, because documents are uploaded). */
@Getter
@Setter
public class OrganizationRegistrationRequest {

    @NotBlank(message = "Organization name is required")
    @Size(max = 150, message = "Organization name is too long")
    private String organizationName;

    @NotNull(message = "Organization type is required")
    private OrganizationType organizationType;

    @NotBlank(message = "Official email is required")
    @Email(message = "Official email is not valid")
    @Size(max = 150)
    private String officialEmail;

    @NotBlank(message = "Contact number is required")
    @Pattern(regexp = "^[0-9+()\\-\\s]{7,20}$", message = "Contact number is not valid")
    private String contactNumber;

    @NotBlank(message = "Address is required")
    @Size(max = 500, message = "Address is too long")
    private String address;

    @NotBlank(message = "Administrator full name is required")
    @Size(max = 100)
    private String adminFullName;

    @NotBlank(message = "Administrator designation is required")
    @Size(max = 100)
    private String adminDesignation;

    @NotBlank(message = "Administrator username is required")
    @Pattern(regexp = "^[A-Za-z0-9._-]{3,50}$",
            message = "Username must be 3 to 50 characters: letters, numbers, dot, underscore or hyphen")
    private String adminUsername;

    @NotBlank(message = "Password is required")
    @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).{8,100}$",
            message = "Password must be 8 to 100 characters and contain letters and numbers")
    private String adminPassword;

    /** Photo ID or official ID card of the applicant (PDF, PNG or JPG). Required. */
    private MultipartFile idProof;

    /** Letter proving the applicant may represent the organization. Required. */
    private MultipartFile authorizationLetter;

    /** Registration certificate or similar. Optional. */
    private MultipartFile organizationCertificate;

    /** Any other supporting document. Optional. */
    private MultipartFile otherDocument;
}
