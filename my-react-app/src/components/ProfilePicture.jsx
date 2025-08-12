import React, { useState } from 'react';

const ProfilePicture = ({ 
  src, 
  alt = "Profile Picture", 
  size = 100, 
  fallbackSrc = "/assets/img/default.png",
  className = "",
  style = {}
}) => {
  const [imageError, setImageError] = useState(false);
  const [isLoading, setIsLoading] = useState(true);

  const handleImageError = () => {
    setImageError(true);
    setIsLoading(false);
  };

  const handleImageLoad = () => {
    setIsLoading(false);
  };

  // Generate initials from name for fallback
  const generateInitials = (name) => {
    if (!name) return 'U';
    return name
      .split(' ')
      .map(word => word.charAt(0).toUpperCase())
      .slice(0, 2)
      .join('');
  };

  // Create a color based on the name
  const getInitialsColor = (name) => {
    if (!name) return '#007bff';
    let hash = 0;
    for (let i = 0; i < name.length; i++) {
      hash = name.charCodeAt(i) + ((hash << 5) - hash);
    }
    const hue = Math.abs(hash) % 360;
    return `hsl(${hue}, 65%, 55%)`;
  };

  const imageStyle = {
    height: size,
    width: size,
    borderRadius: '50%',
    objectFit: 'cover',
    border: '3px solid #e9ecef',
    boxShadow: '0 2px 8px rgba(0,0,0,0.1)',
    ...style
  };

  const fallbackStyle = {
    height: size,
    width: size,
    borderRadius: '50%',
    backgroundColor: getInitialsColor(alt),
    color: 'white',
    display: 'flex',
    alignItems: 'center',
    justifyContent: 'center',
    fontSize: size * 0.35,
    fontWeight: 'bold',
    border: '3px solid #e9ecef',
    boxShadow: '0 2px 8px rgba(0,0,0,0.1)',
    textShadow: '0 1px 2px rgba(0,0,0,0.3)',
    ...style
  };

  // If there's a custom src and no error, try to load it
  if (src && !imageError) {
    return (
      <div className={`position-relative ${className}`}>
        {isLoading && (
          <div 
            style={fallbackStyle}
            className="d-flex align-items-center justify-content-center"
          >
            <div className="spinner-border spinner-border-sm text-light" role="status">
              <span className="visually-hidden">Loading...</span>
            </div>
          </div>
        )}
        <img
          src={src}
          alt={alt}
          style={{
            ...imageStyle,
            display: isLoading ? 'none' : 'block'
          }}
          onError={handleImageError}
          onLoad={handleImageLoad}
        />
      </div>
    );
  }

  // Try to load the fallback image
  if (!imageError && fallbackSrc) {
    return (
      <div className={`position-relative ${className}`}>
        {isLoading && (
          <div 
            style={fallbackStyle}
            className="d-flex align-items-center justify-content-center"
          >
            <div className="spinner-border spinner-border-sm text-light" role="status">
              <span className="visually-hidden">Loading...</span>
            </div>
          </div>
        )}
        <img
          src={fallbackSrc}
          alt={alt}
          style={{
            ...imageStyle,
            display: isLoading ? 'none' : 'block'
          }}
          onError={() => {
            setImageError(true);
            setIsLoading(false);
          }}
          onLoad={handleImageLoad}
        />
      </div>
    );
  }

  // Ultimate fallback - show initials
  return (
    <div 
      className={`d-flex align-items-center justify-content-center ${className}`}
      style={fallbackStyle}
      title={alt}
    >
      {generateInitials(alt)}
    </div>
  );
};

export default ProfilePicture;
